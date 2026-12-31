use crate::classify::{FolderType, classify};
use serde::{Deserialize, Serialize};
use std::collections::{BTreeMap, BTreeSet};

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct AppEntry {
    pub package: String,
    pub label: String,
    pub android_category: Option<i32>,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum Origin {
    Auto,
    Manual,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct Assignment {
    pub folder: FolderType,
    pub origin: Origin,
}

#[derive(Debug, Default, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct Layout {
    pub assignments: BTreeMap<String, Assignment>,
}

#[derive(Debug, Default, Clone, PartialEq, Eq)]
pub struct SyncReport {
    pub added: Vec<String>,
    pub removed: Vec<String>,
}

impl Layout {
    pub fn new() -> Self {
        Self::default()
    }

    /// Añade las apps nuevas con su carpeta automática y quita las desinstaladas.
    pub fn sync(&mut self, apps: &[AppEntry]) -> SyncReport {
        let present: BTreeSet<&str> = apps.iter().map(|a| a.package.as_str()).collect();
        let removed: Vec<String> = self
            .assignments
            .keys()
            .filter(|k| !present.contains(k.as_str()))
            .cloned()
            .collect();
        for package in &removed {
            self.assignments.remove(package);
        }

        let mut added = Vec::new();
        for app in apps {
            if !self.assignments.contains_key(&app.package) {
                let folder = classify(app.android_category, &app.package, &app.label).folder;
                self.assignments.insert(
                    app.package.clone(),
                    Assignment { folder, origin: Origin::Auto },
                );
                added.push(app.package.clone());
            }
        }
        SyncReport { added, removed }
    }

    /// Recalcula solo las asignaciones automáticas. Las manuales nunca se mueven.
    pub fn reclassify_auto(&mut self, apps: &[AppEntry]) -> usize {
        let mut changed = 0;
        for app in apps {
            if let Some(assignment) = self.assignments.get_mut(&app.package)
                && assignment.origin == Origin::Auto
            {
                let folder = classify(app.android_category, &app.package, &app.label).folder;
                if assignment.folder != folder {
                    assignment.folder = folder;
                    changed += 1;
                }
            }
        }
        changed
    }

    /// Mueve una app a mano. Desde ese momento la asignación es manual.
    pub fn move_manual(&mut self, package: &str, folder: FolderType) -> bool {
        match self.assignments.get_mut(package) {
            Some(assignment) => {
                assignment.folder = folder;
                assignment.origin = Origin::Manual;
                true
            }
            None => false,
        }
    }

    pub fn assignment(&self, package: &str) -> Option<&Assignment> {
        self.assignments.get(package)
    }

    pub fn folder_of(&self, package: &str) -> Option<FolderType> {
        self.assignments.get(package).map(|a| a.folder)
    }

    pub fn assignments(&self) -> &BTreeMap<String, Assignment> {
        &self.assignments
    }

    pub fn members(&self, folder: FolderType) -> Vec<&str> {
        self.assignments
            .iter()
            .filter(|(_, a)| a.folder == folder)
            .map(|(package, _)| package.as_str())
            .collect()
    }

    /// Carpetas que tienen al menos una app, en el orden de `FolderType::ALL`.
    pub fn non_empty_folders(&self) -> Vec<FolderType> {
        FolderType::ALL
            .into_iter()
            .filter(|f| self.assignments.values().any(|a| a.folder == *f))
            .collect()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn app(package: &str, label: &str, category: Option<i32>) -> AppEntry {
        AppEntry { package: package.into(), label: label.into(), android_category: category }
    }

    #[test]
    fn sync_assigns_new_apps_automatically() {
        let mut layout = Layout::new();
        let apps = vec![app("com.whatsapp", "WhatsApp", None), app("com.acme", "Acme", None)];
        let report = layout.sync(&apps);
        assert_eq!(report.added.len(), 2);
        assert_eq!(layout.folder_of_for_test("com.whatsapp"), FolderType::Communication);
        assert_eq!(layout.folder_of_for_test("com.acme"), FolderType::Other);
    }

    #[test]
    fn sync_removes_uninstalled_apps() {
        let mut layout = Layout::new();
        layout.sync(&[app("com.whatsapp", "WhatsApp", None), app("com.acme", "Acme", None)]);
        let report = layout.sync(&[app("com.acme", "Acme", None)]);
        assert_eq!(report.removed, vec!["com.whatsapp".to_string()]);
        assert!(layout.assignment("com.whatsapp").is_none());
    }

    #[test]
    fn manual_move_survives_reclassification() {
        let mut layout = Layout::new();
        let apps = vec![app("com.whatsapp", "WhatsApp", None)];
        layout.sync(&apps);
        assert!(layout.move_manual("com.whatsapp", FolderType::Productivity));
        let changed = layout.reclassify_auto(&apps);
        assert_eq!(changed, 0);
        assert_eq!(layout.folder_of_for_test("com.whatsapp"), FolderType::Productivity);
        assert_eq!(layout.assignment("com.whatsapp").unwrap().origin, Origin::Manual);
    }

    #[test]
    fn auto_assignment_follows_new_information() {
        let mut layout = Layout::new();
        layout.sync(&[app("com.acme", "Acme", None)]);
        let changed = layout.reclassify_auto(&[app("com.acme", "Acme", Some(0))]);
        assert_eq!(changed, 1);
        assert_eq!(layout.folder_of_for_test("com.acme"), FolderType::Games);
    }

    #[test]
    fn move_unknown_app_fails() {
        let mut layout = Layout::new();
        assert!(!layout.move_manual("com.nope", FolderType::Games));
    }

    #[test]
    fn non_empty_folders_keep_display_order() {
        let mut layout = Layout::new();
        layout.sync(&[app("com.acme", "Acme", None), app("com.whatsapp", "WhatsApp", None)]);
        assert_eq!(layout.non_empty_folders(), vec![FolderType::Communication, FolderType::Other]);
    }

    impl Layout {
        fn folder_of_for_test(&self, package: &str) -> FolderType {
            self.assignment(package).expect("app asignada").folder
        }
    }
}
