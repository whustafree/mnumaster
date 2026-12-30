use crate::folders::Layout;
use serde::{Deserialize, Serialize};

pub const SCHEMA_VERSION: u32 = 2;

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct StoredTheme {
    pub id: u64,
    pub name: String,
    pub tint_argb: u32,
    pub opacity: f32,
    pub border_argb: u32,
    pub text_argb: u32,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, Default)]
pub struct Snapshot {
    pub layout: Layout,
    pub themes: Vec<StoredTheme>,
    pub active_theme: Option<u64>,
    pub hidden: Vec<String>,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum BackupError {
    Invalid,
    UnsupportedVersion(u32),
}

#[derive(Serialize, Deserialize)]
struct Envelope {
    schema_version: u32,
    state: Snapshot,
}

pub fn export(snapshot: &Snapshot) -> Result<String, BackupError> {
    let envelope = Envelope { schema_version: SCHEMA_VERSION, state: snapshot.clone() };
    serde_json::to_string_pretty(&envelope).map_err(|_| BackupError::Invalid)
}

pub fn import(json: &str) -> Result<Snapshot, BackupError> {
    let value: serde_json::Value = serde_json::from_str(json).map_err(|_| BackupError::Invalid)?;
    let version = value
        .get("schema_version")
        .and_then(|v| v.as_u64())
        .ok_or(BackupError::Invalid)? as u32;
    if version != SCHEMA_VERSION {
        return Err(BackupError::UnsupportedVersion(version));
    }
    let envelope: Envelope = serde_json::from_value(value).map_err(|_| BackupError::Invalid)?;
    Ok(envelope.state)
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::classify::FolderType;
    use crate::folders::AppEntry;

    fn sample() -> Snapshot {
        let mut layout = Layout::new();
        layout.sync(&[AppEntry {
            package: "com.whatsapp".into(),
            label: "WhatsApp".into(),
            android_category: None,
        }]);
        layout.move_manual("com.whatsapp", FolderType::Games);
        Snapshot {
            layout,
            themes: vec![StoredTheme {
                id: 1,
                name: "Oscuro".into(),
                tint_argb: 0xFF1A1F3B,
                opacity: 0.7,
                border_argb: 0x66FFFFFF,
                text_argb: 0xFFFFFFFF,
            }],
            active_theme: Some(1),
            hidden: vec!["com.oculta".into()],
        }
    }

    #[test]
    fn export_then_import_restores_everything() {
        let snapshot = sample();
        let json = export(&snapshot).unwrap();
        assert_eq!(import(&json).unwrap(), snapshot);
    }

    #[test]
    fn rejects_garbage() {
        assert_eq!(import("no es json"), Err(BackupError::Invalid));
    }

    #[test]
    fn rejects_future_schema() {
        let json = r#"{"schema_version": 99, "state": {}}"#;
        assert_eq!(import(json), Err(BackupError::UnsupportedVersion(99)));
    }

    #[test]
    fn export_includes_schema_version() {
        let json = export(&Snapshot::default()).unwrap();
        assert!(json.contains("\"schema_version\": 2"));
    }
}
