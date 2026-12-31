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

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct LauncherSettings {
    pub show_clock: bool,
    pub clock_small: bool,
    pub show_favorites: bool,
    pub show_search_bar: bool,
    pub show_folder_labels: bool,
    pub folder_columns: u32,
    pub glass_blur: bool,
    pub drawer_list: bool,
    pub hidden_categories: Vec<String>,
    #[serde(default)]
    pub weather_city: String,
    #[serde(default)]
    pub drawer_side: bool,
    #[serde(default)]
    pub left_panel_apps: Vec<String>,
    #[serde(default)]
    pub left_panel_direct: bool,
}

impl Default for LauncherSettings {
    fn default() -> Self {
        Self {
            show_clock: true,
            clock_small: false,
            show_favorites: true,
            show_search_bar: true,
            show_folder_labels: true,
            folder_columns: 3,
            glass_blur: true,
            drawer_list: false,
            hidden_categories: Vec::new(),
            weather_city: String::new(),
            drawer_side: false,
            left_panel_apps: Vec::new(),
            left_panel_direct: false,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, Default)]
pub struct Snapshot {
    pub layout: Layout,
    pub themes: Vec<StoredTheme>,
    pub active_theme: Option<u64>,
    pub hidden: Vec<String>,
    #[serde(default)]
    pub settings: LauncherSettings,
    #[serde(default)]
    pub folder_names: std::collections::BTreeMap<String, String>,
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
            ..Default::default()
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
