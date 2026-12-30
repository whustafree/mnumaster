use std::sync::Mutex;

use crate::ai::{self, Proposal};
use crate::backup;
use crate::classify::FolderType;
use crate::folders::{AppEntry, Layout};
use crate::search;
use crate::themes;

#[derive(Debug, uniffi::Error)]
pub enum CoreError {
    InvalidInput { detail: String },
    NotFound { detail: String },
    Storage { detail: String },
}

impl std::fmt::Display for CoreError {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        match self {
            CoreError::InvalidInput { detail }
            | CoreError::NotFound { detail }
            | CoreError::Storage { detail } => write!(f, "{detail}"),
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct AppInfo {
    pub package_name: String,
    pub label: String,
    pub android_category: Option<i32>,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SyncSummary {
    pub added: u32,
    pub removed: u32,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FolderView {
    pub key: String,
    pub name: String,
    pub packages: Vec<String>,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct ProposalView {
    pub id: u64,
    pub folder_key: String,
    pub folder_name: String,
    pub packages: Vec<String>,
    pub explanation: String,
}

#[derive(Debug, Clone, Copy, uniffi::Record)]
pub struct ContrastResult {
    pub ratio: f64,
    pub passes: bool,
    pub suggested_text_argb: u32,
}

struct State {
    apps: Vec<AppEntry>,
    layout: Layout,
    pending: Vec<(u64, Proposal)>,
    next_id: u64,
}

#[derive(uniffi::Object)]
pub struct Launcher {
    state: Mutex<State>,
}

fn lock(m: &Mutex<State>) -> std::sync::MutexGuard<'_, State> {
    m.lock().unwrap_or_else(|poisoned| poisoned.into_inner())
}

fn to_entry(app: AppInfo) -> AppEntry {
    AppEntry {
        package: app.package_name,
        label: app.label,
        android_category: app.android_category,
    }
}

fn to_info(app: &AppEntry) -> AppInfo {
    AppInfo {
        package_name: app.package.clone(),
        label: app.label.clone(),
        android_category: app.android_category,
    }
}

fn parse_folder(key: &str) -> Result<FolderType, CoreError> {
    FolderType::from_key(key).ok_or_else(|| CoreError::InvalidInput {
        detail: format!("carpeta desconocida: {key}"),
    })
}

impl Default for Launcher {
    fn default() -> Self {
        Self::new()
    }
}

#[uniffi::export]
impl Launcher {
    #[uniffi::constructor]
    pub fn new() -> Self {
        Launcher {
            state: Mutex::new(State {
                apps: Vec::new(),
                layout: Layout::new(),
                pending: Vec::new(),
                next_id: 1,
            }),
        }
    }

    /// Sincroniza la lista de apps instaladas. Las nuevas entran en su carpeta automática.
    pub fn sync_apps(&self, apps: Vec<AppInfo>) -> SyncSummary {
        let mut state = lock(&self.state);
        let entries: Vec<AppEntry> = apps.into_iter().map(to_entry).collect();
        let report = state.layout.sync(&entries);
        state.apps = entries;
        SyncSummary {
            added: report.added.len() as u32,
            removed: report.removed.len() as u32,
        }
    }

    pub fn search_apps(&self, query: String, limit: u32) -> Vec<AppInfo> {
        let state = lock(&self.state);
        search::search(&query, &state.apps, limit as usize)
            .into_iter()
            .map(to_info)
            .collect()
    }

    /// Carpetas con al menos una app, con las apps ordenadas por nombre.
    pub fn list_folders(&self) -> Vec<FolderView> {
        let state = lock(&self.state);
        let mut sorted: Vec<&AppEntry> = state.apps.iter().collect();
        sorted.sort_by_key(|a| a.label.to_lowercase());
        state
            .layout
            .non_empty_folders()
            .into_iter()
            .map(|folder| FolderView {
                key: folder.key().to_string(),
                name: folder.label_es().to_string(),
                packages: sorted
                    .iter()
                    .filter(|a| state.layout.folder_of(&a.package) == Some(folder))
                    .map(|a| a.package.clone())
                    .collect(),
            })
            .collect()
    }

    /// Mueve una app a una carpeta a mano. Queda como asignación manual.
    pub fn move_app(&self, package_name: String, folder_key: String) -> Result<(), CoreError> {
        let folder = parse_folder(&folder_key)?;
        let mut state = lock(&self.state);
        if state.layout.move_manual(&package_name, folder) {
            Ok(())
        } else {
            Err(CoreError::NotFound {
                detail: format!("app no instalada: {package_name}"),
            })
        }
    }

    /// Interpreta una orden en lenguaje natural. No cambia nada hasta `accept_proposal`.
    pub fn ask(&self, prompt: String) -> Option<ProposalView> {
        let mut state = lock(&self.state);
        let proposal = ai::propose(&prompt, &state.apps)?;
        let id = state.next_id;
        state.next_id += 1;
        let view = ProposalView {
            id,
            folder_key: proposal.folder.key().to_string(),
            folder_name: proposal.folder.label_es().to_string(),
            packages: proposal.packages.clone(),
            explanation: proposal.explanation.clone(),
        };
        state.pending.push((id, proposal));
        Some(view)
    }

    pub fn accept_proposal(&self, id: u64) -> Result<u32, CoreError> {
        let mut state = lock(&self.state);
        let index = state
            .pending
            .iter()
            .position(|(pid, _)| *pid == id)
            .ok_or_else(|| CoreError::NotFound {
                detail: format!("propuesta {id} no existe"),
            })?;
        let (_, proposal) = state.pending.remove(index);
        let State { layout, .. } = &mut *state;
        Ok(ai::apply(layout, &proposal) as u32)
    }

    pub fn reject_proposal(&self, id: u64) -> Result<(), CoreError> {
        let mut state = lock(&self.state);
        let before = state.pending.len();
        state.pending.retain(|(pid, _)| *pid != id);
        if state.pending.len() == before {
            Err(CoreError::NotFound {
                detail: format!("propuesta {id} no existe"),
            })
        } else {
            Ok(())
        }
    }

    pub fn check_contrast(&self, text_argb: u32, tint_argb: u32, opacity: f32) -> ContrastResult {
        let check = themes::check_contrast(text_argb, tint_argb, opacity);
        ContrastResult {
            ratio: check.ratio,
            passes: check.passes,
            suggested_text_argb: check.suggested_text_argb,
        }
    }

    pub fn export_backup(&self) -> Result<String, CoreError> {
        let state = lock(&self.state);
        backup::export(&state.layout).map_err(|_| CoreError::Storage {
            detail: "no se pudo exportar la copia".into(),
        })
    }

    pub fn import_backup(&self, json: String) -> Result<(), CoreError> {
        let layout = backup::import(&json).map_err(|e| match e {
            backup::BackupError::Invalid => CoreError::InvalidInput {
                detail: "copia no válida".into(),
            },
            backup::BackupError::UnsupportedVersion(v) => CoreError::InvalidInput {
                detail: format!("versión de copia no soportada: {v}"),
            },
        })?;
        lock(&self.state).layout = layout;
        Ok(())
    }
}
