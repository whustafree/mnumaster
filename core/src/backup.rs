use crate::folders::Layout;
use serde::{Deserialize, Serialize};

pub const SCHEMA_VERSION: u32 = 1;

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum BackupError {
    Invalid,
    UnsupportedVersion(u32),
}

#[derive(Serialize, Deserialize)]
struct Envelope {
    schema_version: u32,
    layout: Layout,
}

pub fn export(layout: &Layout) -> Result<String, BackupError> {
    let envelope = Envelope { schema_version: SCHEMA_VERSION, layout: layout.clone() };
    serde_json::to_string_pretty(&envelope).map_err(|_| BackupError::Invalid)
}

pub fn import(json: &str) -> Result<Layout, BackupError> {
    let envelope: Envelope = serde_json::from_str(json).map_err(|_| BackupError::Invalid)?;
    if envelope.schema_version != SCHEMA_VERSION {
        return Err(BackupError::UnsupportedVersion(envelope.schema_version));
    }
    Ok(envelope.layout)
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::folders::AppEntry;

    #[test]
    fn export_then_import_restores_layout() {
        let mut layout = Layout::new();
        layout.sync(&[AppEntry {
            package: "com.whatsapp".into(),
            label: "WhatsApp".into(),
            android_category: None,
        }]);
        layout.move_manual("com.whatsapp", crate::classify::FolderType::Games);

        let json = export(&layout).unwrap();
        let restored = import(&json).unwrap();
        assert_eq!(restored, layout);
    }

    #[test]
    fn rejects_garbage() {
        assert_eq!(import("no es json"), Err(BackupError::Invalid));
    }

    #[test]
    fn rejects_future_schema() {
        let json = r#"{"schema_version": 99, "layout": {"assignments": {}}}"#;
        assert_eq!(import(json), Err(BackupError::UnsupportedVersion(99)));
    }

    #[test]
    fn export_includes_schema_version() {
        let json = export(&Layout::new()).unwrap();
        assert!(json.contains("\"schema_version\": 1"));
    }
}
