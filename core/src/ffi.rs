use std::collections::{BTreeMap, BTreeSet, HashMap};
use std::sync::Mutex;

use crate::ai::{self, Proposal};
use crate::backup::{self, BackupError, FolderCustom, LauncherSettings, Snapshot, Sticker, StoredTheme, WidgetPlacement};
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

#[derive(Debug, Clone, uniffi::Record)]
pub struct GlassThemeView {
    pub id: u64,
    pub name: String,
    pub tint_argb: u32,
    pub opacity: f32,
    pub border_argb: u32,
    pub text_argb: u32,
    pub active: bool,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FolderCustomView {
    pub icon_package: String,
    pub tint_argb: Option<u32>,
    pub preview_style: String,
    pub tap_first_app: bool,
}

impl From<FolderCustom> for FolderCustomView {
    fn from(c: FolderCustom) -> Self {
        Self {
            icon_package: c.icon_package,
            tint_argb: c.tint_argb,
            preview_style: c.preview_style,
            tap_first_app: c.tap_first_app,
        }
    }
}

impl From<FolderCustomView> for FolderCustom {
    fn from(c: FolderCustomView) -> Self {
        Self {
            icon_package: c.icon_package,
            tint_argb: c.tint_argb,
            preview_style: c.preview_style,
            tap_first_app: c.tap_first_app,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct StickerView {
    pub kind: String,
    pub content: String,
    pub x: f32,
    pub y: f32,
    pub scale: f32,
}

impl From<Sticker> for StickerView {
    fn from(s: Sticker) -> Self {
        Self { kind: s.kind, content: s.content, x: s.x, y: s.y, scale: s.scale }
    }
}

impl From<StickerView> for Sticker {
    fn from(s: StickerView) -> Self {
        Self { kind: s.kind, content: s.content, x: s.x, y: s.y, scale: s.scale }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct WidgetView {
    pub provider: String,
    pub app_widget_id: i32,
    pub page: String,
}

impl From<WidgetPlacement> for WidgetView {
    fn from(w: WidgetPlacement) -> Self {
        Self { provider: w.provider, app_widget_id: w.app_widget_id, page: w.page }
    }
}

impl From<WidgetView> for WidgetPlacement {
    fn from(w: WidgetView) -> Self {
        Self { provider: w.provider, app_widget_id: w.app_widget_id, page: w.page }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct SettingsView {
    pub show_clock: bool,
    pub clock_small: bool,
    pub show_favorites: bool,
    pub show_search_bar: bool,
    pub show_folder_labels: bool,
    pub folder_columns: u32,
    pub glass_blur: bool,
    pub drawer_list: bool,
    pub hidden_categories: Vec<String>,
    pub weather_city: String,
    pub drawer_side: bool,
    pub left_panel_apps: Vec<String>,
    pub left_panel_direct: bool,
    pub favorites: Vec<String>,
    pub pages: Vec<String>,
    pub default_page: String,
    pub ambient_theme: bool,
    pub notification_badges: bool,
    pub private_pin: String,
    pub gestures: HashMap<String, String>,
    pub page_transition: String,
    pub grayscale: bool,
    pub landscape_layout: bool,
    pub infinite_scroll: bool,
    pub font_choice: String,
    pub font_scale: f32,
    pub weather_details: bool,
    pub search_engines: Vec<String>,
    pub news_feeds: Vec<String>,
    pub stickers: Vec<StickerView>,
    pub widgets: Vec<WidgetView>,
    pub widget_stack_cover: bool,
    pub folder_custom: HashMap<String, FolderCustomView>,
}

impl From<LauncherSettings> for SettingsView {
    fn from(s: LauncherSettings) -> Self {
        Self {
            show_clock: s.show_clock,
            clock_small: s.clock_small,
            show_favorites: s.show_favorites,
            show_search_bar: s.show_search_bar,
            show_folder_labels: s.show_folder_labels,
            folder_columns: s.folder_columns,
            glass_blur: s.glass_blur,
            drawer_list: s.drawer_list,
            hidden_categories: s.hidden_categories,
            weather_city: s.weather_city,
            drawer_side: s.drawer_side,
            left_panel_apps: s.left_panel_apps,
            left_panel_direct: s.left_panel_direct,
            favorites: s.favorites,
            pages: s.pages,
            default_page: s.default_page,
            ambient_theme: s.ambient_theme,
            notification_badges: s.notification_badges,
            private_pin: s.private_pin,
            gestures: s.gestures.into_iter().collect(),
            page_transition: s.page_transition,
            grayscale: s.grayscale,
            landscape_layout: s.landscape_layout,
            infinite_scroll: s.infinite_scroll,
            font_choice: s.font_choice,
            font_scale: s.font_scale,
            weather_details: s.weather_details,
            search_engines: s.search_engines,
            news_feeds: s.news_feeds,
            stickers: s.stickers.into_iter().map(Into::into).collect(),
            widgets: s.widgets.into_iter().map(Into::into).collect(),
            widget_stack_cover: s.widget_stack_cover,
            folder_custom: s.folder_custom.into_iter().map(|(k, v)| (k, v.into())).collect(),
        }
    }
}

pub(crate) struct State {
    pub(crate) apps: Vec<AppEntry>,
    pub(crate) layout: Layout,
    pub(crate) hidden: BTreeSet<String>,
    pub(crate) themes: Vec<StoredTheme>,
    pub(crate) active_theme: Option<u64>,
    pub(crate) settings: LauncherSettings,
    pub(crate) folder_names: BTreeMap<String, String>,
    pub(crate) pending: Vec<(u64, Proposal)>,
    pub(crate) next_id: u64,
}

impl State {
    fn is_visible(&self, package: &str) -> bool {
        !self.hidden.contains(package)
    }

    fn sorted_visible_apps(&self) -> Vec<&AppEntry> {
        let mut sorted: Vec<&AppEntry> = self
            .apps
            .iter()
            .filter(|a| self.is_visible(&a.package))
            .collect();
        sorted.sort_by_key(|a| a.label.to_lowercase());
        sorted
    }

    fn next_theme_id(&self) -> u64 {
        self.themes.iter().map(|t| t.id).max().unwrap_or(0) + 1
    }

    fn theme_view(&self, theme: &StoredTheme) -> GlassThemeView {
        GlassThemeView {
            id: theme.id,
            name: theme.name.clone(),
            tint_argb: theme.tint_argb,
            opacity: theme.opacity,
            border_argb: theme.border_argb,
            text_argb: theme.text_argb,
            active: self.active_theme == Some(theme.id),
        }
    }
}

pub(crate) fn default_themes() -> Vec<StoredTheme> {
    vec![
        StoredTheme { id: 1, name: "Cristal oscuro".into(), tint_argb: 0xFF1A_1F3B, opacity: 0.7, border_argb: 0x66FF_FFFF, text_argb: 0xFFFF_FFFF },
        StoredTheme { id: 2, name: "Cristal claro".into(), tint_argb: 0xFFE8EDF8, opacity: 0.72, border_argb: 0x66000000, text_argb: 0xFF101522 },
        StoredTheme { id: 3, name: "Amatista".into(), tint_argb: 0xFF3B1A2F, opacity: 0.7, border_argb: 0x80FFB3D9, text_argb: 0xFFFF_FFFF },
        StoredTheme { id: 4, name: "Esmeralda".into(), tint_argb: 0xFF0F3B2E, opacity: 0.7, border_argb: 0x80B8FFC4, text_argb: 0xFFFF_FFFF },
        StoredTheme { id: 5, name: "Índigo".into(), tint_argb: 0xFF1A2F3B, opacity: 0.68, border_argb: 0x80A8E6FF, text_argb: 0xFFFF_FFFF },
        StoredTheme { id: 6, name: "Obsidiana".into(), tint_argb: 0xFF000000, opacity: 0.85, border_argb: 0x33FFFFFF, text_argb: 0xFFFF_FFFF },
    ]
}

#[derive(uniffi::Object)]
pub struct Launcher {
    state: Mutex<State>,
}

fn hash_pin(pin: &str) -> String {
    let mut h: u64 = 0xcbf29ce484222325;
    for b in pin.as_bytes() {
        h ^= *b as u64;
        h = h.wrapping_mul(0x100000001b3);
    }
    format!("{:016x}", h)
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
                hidden: BTreeSet::new(),
                themes: default_themes(),
                active_theme: Some(1),
                settings: LauncherSettings::default(),
                folder_names: BTreeMap::new(),
                pending: Vec::new(),
                next_id: 1,
            }),
        }
    }

    /// Abre el launcher cargando su estado desde una base SQLite en la ruta indicada.
    #[uniffi::constructor]
    pub fn open(db_path: String) -> Result<Self, CoreError> {
        let launcher = Self::new();
        crate::store::load_from(&db_path, &mut lock(&launcher.state))
            .map_err(|detail| CoreError::Storage { detail })?;
        Ok(launcher)
    }

    /// Guarda el estado completo en la base SQLite.
    pub fn persist_to(&self, db_path: String) -> Result<(), CoreError> {
        crate::store::save_to(&db_path, &lock(&self.state))
            .map_err(|detail| CoreError::Storage { detail })
    }

    /// Sincroniza la lista de apps instaladas. Las nuevas entran en su carpeta automática.
    pub fn sync_apps(&self, apps: Vec<AppInfo>) -> SyncSummary {
        let mut state = lock(&self.state);
        let entries: Vec<AppEntry> = apps.into_iter().map(to_entry).collect();
        let report = state.layout.sync(&entries);
        state.layout.reclassify_auto(&entries);
        let installed: BTreeSet<String> = entries.iter().map(|a| a.package.clone()).collect();
        state.hidden.retain(|p| installed.contains(p));
        state.apps = entries;
        SyncSummary {
            added: report.added.len() as u32,
            removed: report.removed.len() as u32,
        }
    }

    pub fn settings(&self) -> SettingsView {
        lock(&self.state).settings.clone().into()
    }

    pub fn set_setting(&self, key: String, value: bool) -> Result<(), CoreError> {
        let mut state = lock(&self.state);
        let s = &mut state.settings;
        match key.as_str() {
            "show_clock" => s.show_clock = value,
            "clock_small" => s.clock_small = value,
            "show_favorites" => s.show_favorites = value,
            "show_search_bar" => s.show_search_bar = value,
            "show_folder_labels" => s.show_folder_labels = value,
            "glass_blur" => s.glass_blur = value,
            "drawer_list" => s.drawer_list = value,
            "drawer_side" => s.drawer_side = value,
            "left_panel_direct" => s.left_panel_direct = value,
            "ambient_theme" => s.ambient_theme = value,
            "notification_badges" => s.notification_badges = value,
            "grayscale" => s.grayscale = value,
            "landscape_layout" => s.landscape_layout = value,
            "infinite_scroll" => s.infinite_scroll = value,
            "weather_details" => s.weather_details = value,
            "widget_stack_cover" => s.widget_stack_cover = value,
            _ => return Err(CoreError::InvalidInput { detail: format!("ajuste desconocido: {key}") }),
        }
        Ok(())
    }

    pub fn set_left_panel_apps(&self, packages: Vec<String>) {
        let mut state = lock(&self.state);
        let visible: BTreeSet<String> = state
            .apps
            .iter()
            .filter(|a| state.is_visible(&a.package))
            .map(|a| a.package.clone())
            .collect();
        state.settings.left_panel_apps = packages.into_iter().filter(|p| visible.contains(p)).collect();
    }

    /// Reemplaza la fila de favoritos (iconos de la barra) por las apps elegidas, en ese orden.
    pub fn set_favorites(&self, packages: Vec<String>) -> Result<(), CoreError> {
        let mut state = lock(&self.state);
        if packages.len() > 6 {
            return Err(CoreError::InvalidInput { detail: "máximo 6 favoritos".into() });
        }
        let visible: BTreeSet<String> = state.apps.iter()
            .filter(|a| state.is_visible(&a.package))
            .map(|a| a.package.clone()).collect();
        let mut result = Vec::new();
        for p in packages {
            if !visible.contains(&p) {
                return Err(CoreError::InvalidInput { detail: format!("app no visible: {p}") });
            }
            if !result.contains(&p) { result.push(p); }
        }
        state.settings.favorites = result;
        Ok(())
    }

    /// Páginas modulares activas en orden: home, apps, search, news, widgets.
    pub fn set_pages(&self, pages: Vec<String>) -> Result<(), CoreError> {
        const ALLOWED: &[&str] = &["home", "apps", "search", "news", "widgets"];
        if pages.is_empty() || pages.len() > 6 || pages.iter().any(|p| !ALLOWED.contains(&p.as_str())) {
            return Err(CoreError::InvalidInput { detail: "páginas inválidas".into() });
        }
        let mut state = lock(&self.state);
        let mut unique = Vec::new();
        for p in pages { if !unique.contains(&p) { unique.push(p); } }
        if !unique.contains(&state.settings.default_page) {
            state.settings.default_page = unique[0].clone();
        }
        state.settings.pages = unique;
        Ok(())
    }

    pub fn set_default_page(&self, page: String) -> Result<(), CoreError> {
        let mut state = lock(&self.state);
        if !state.settings.pages.contains(&page) {
            return Err(CoreError::InvalidInput { detail: "esa página no está activa".into() });
        }
        state.settings.default_page = page;
        Ok(())
    }

    pub fn set_folder_custom(&self, folder_key: String, custom: FolderCustomView) -> Result<(), CoreError> {
        parse_folder(&folder_key)?;
        lock(&self.state).settings.folder_custom.insert(folder_key, custom.into());
        Ok(())
    }

    pub fn clear_folder_custom(&self, folder_key: String) {
        lock(&self.state).settings.folder_custom.remove(&folder_key);
    }

    pub fn set_gesture(&self, gesture: String, action: String) {
        lock(&self.state).settings.gestures.insert(gesture, action);
    }

    pub fn set_page_transition(&self, transition: String) {
        lock(&self.state).settings.page_transition = transition;
    }

    pub fn set_font(&self, font: String) {
        lock(&self.state).settings.font_choice = font;
    }

    pub fn set_font_scale(&self, scale: f32) {
        lock(&self.state).settings.font_scale = scale.clamp(0.8, 1.4);
    }

    pub fn set_stickers(&self, stickers: Vec<StickerView>) {
        lock(&self.state).settings.stickers = stickers.into_iter().map(Into::into).collect();
    }

    pub fn set_widgets(&self, widgets: Vec<WidgetView>) {
        lock(&self.state).settings.widgets = widgets.into_iter().map(Into::into).collect();
    }

    pub fn add_news_feed(&self, url: String) -> Result<(), CoreError> {
        let url = url.trim().to_string();
        if !url.starts_with("http://") && !url.starts_with("https://") {
            return Err(CoreError::InvalidInput { detail: "la fuente debe ser una URL http(s)".into() });
        }
        let list = &mut lock(&self.state).settings.news_feeds;
        if !list.contains(&url) { list.push(url); }
        Ok(())
    }

    pub fn remove_news_feed(&self, url: String) {
        lock(&self.state).settings.news_feeds.retain(|u| u != &url);
    }

    pub fn add_search_engine(&self, template: String) -> Result<(), CoreError> {
        let template = template.trim().to_string();
        if !template.contains("{query}") {
            return Err(CoreError::InvalidInput { detail: "usa {query} en la plantilla".into() });
        }
        let list = &mut lock(&self.state).settings.search_engines;
        if !list.contains(&template) { list.push(template); }
        Ok(())
    }

    pub fn remove_search_engine(&self, template: String) {
        lock(&self.state).settings.search_engines.retain(|t| t != &template);
    }

    pub fn set_private_pin(&self, pin: String) -> Result<(), CoreError> {
        if pin.len() != 4 || !pin.chars().all(|c| c.is_ascii_digit()) {
            return Err(CoreError::InvalidInput { detail: "el PIN debe tener 4 dígitos".into() });
        }
        lock(&self.state).settings.private_pin = hash_pin(&pin);
        Ok(())
    }

    pub fn verify_private_pin(&self, pin: String) -> bool {
        let expected = lock(&self.state).settings.private_pin.clone();
        !expected.is_empty() && expected == hash_pin(&pin)
    }

    pub fn has_private_pin(&self) -> bool {
        !lock(&self.state).settings.private_pin.is_empty()
    }

    pub fn clear_private_pin(&self) {
        lock(&self.state).settings.private_pin.clear();
    }

    pub fn set_weather_city(&self, city: String) {
        lock(&self.state).settings.weather_city = city.trim().to_string();
    }

    pub fn set_folder_columns(&self, columns: u32) -> Result<(), CoreError> {
        if !(2..=4).contains(&columns) {
            return Err(CoreError::InvalidInput { detail: "las columnas deben estar entre 2 y 4".into() });
        }
        lock(&self.state).settings.folder_columns = columns;
        Ok(())
    }

    pub fn rename_folder(&self, folder_key: String, name: String) -> Result<(), CoreError> {
        parse_folder(&folder_key)?;
        let name = name.trim().to_string();
        if name.is_empty() {
            return Err(CoreError::InvalidInput { detail: "el nombre no puede estar vacío".into() });
        }
        lock(&self.state).folder_names.insert(folder_key, name);
        Ok(())
    }

    pub fn default_folder_name(&self, folder_key: String, locale: String) -> Result<String, CoreError> {
        Ok(parse_folder(&folder_key)?.label(&locale).to_string())
    }

    pub fn set_category_hidden(&self, folder_key: String, hidden: bool) -> Result<(), CoreError> {
        parse_folder(&folder_key)?;
        let list = &mut lock(&self.state).settings.hidden_categories;
        if hidden {
            if !list.contains(&folder_key) { list.push(folder_key); }
        } else {
            list.retain(|k| k != &folder_key);
        }
        Ok(())
    }

    pub fn reset_settings(&self) {
        let mut state = lock(&self.state);
        state.settings = LauncherSettings::default();
        state.folder_names.clear();
    }

    /// Todas las apps visibles, ordenadas por nombre (para el cajón).
    pub fn visible_apps(&self) -> Vec<AppInfo> {
        let state = lock(&self.state);
        state.sorted_visible_apps().into_iter().map(to_info).collect()
    }

    /// Respuesta rápida para cálculos y conversiones escritos en la búsqueda.
    pub fn quick_answer(&self, query: String) -> Option<String> {
        search::quick_answer(&query)
    }

    pub fn search_apps(&self, query: String, limit: u32) -> Vec<AppInfo> {
        let state = lock(&self.state);
        let visible: Vec<AppEntry> = state.apps.iter().filter(|a| state.is_visible(&a.package)).cloned().collect();
        search::search(&query, &visible, limit as usize)
            .into_iter()
            .map(to_info)
            .collect()
    }

    /// Carpetas con al menos una app visible, con las apps ordenadas por nombre.
    pub fn list_folders(&self, locale: String) -> Vec<FolderView> {
        let state = lock(&self.state);
        let sorted = state.sorted_visible_apps();
        FolderType::ALL
            .into_iter()
            .filter(|f| !state.settings.hidden_categories.contains(&f.key().to_string()))
            .filter_map(|folder| {
                let packages: Vec<String> = sorted
                    .iter()
                    .filter(|a| state.layout.folder_of(&a.package) == Some(folder))
                    .map(|a| a.package.clone())
                    .collect();
                (!packages.is_empty()).then(|| FolderView {
                    key: folder.key().to_string(),
                    name: state
                        .folder_names
                        .get(folder.key())
                        .cloned()
                        .unwrap_or_else(|| folder.label(&locale).to_string()),
                    packages,
                })
            })
            .collect()
    }

    /// Todas las carpetas posibles, aunque estén vacías (para el menú de mover).
    pub fn all_folders(&self, locale: String) -> Vec<FolderView> {
        let state = lock(&self.state);
        FolderType::ALL
            .into_iter()
            .map(|folder| FolderView {
                key: folder.key().to_string(),
                name: state
                    .folder_names
                    .get(folder.key())
                    .cloned()
                    .unwrap_or_else(|| folder.label(&locale).to_string()),
                packages: Vec::new(),
            })
            .collect()
    }

    pub fn hidden_apps(&self) -> Vec<AppInfo> {
        let state = lock(&self.state);
        state
            .apps
            .iter()
            .filter(|a| state.is_visible(&a.package))
            .map(to_info)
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

    pub fn set_hidden(&self, package_name: String, hidden: bool) -> Result<(), CoreError> {
        let mut state = lock(&self.state);
        if !state.apps.iter().any(|a| a.package == package_name) {
            return Err(CoreError::NotFound {
                detail: format!("app no instalada: {package_name}"),
            });
        }
        if hidden {
            state.hidden.insert(package_name);
        } else {
            state.hidden.remove(&package_name);
        }
        Ok(())
    }

    pub fn list_themes(&self) -> Vec<GlassThemeView> {
        let state = lock(&self.state);
        state.themes.iter().map(|t| state.theme_view(t)).collect()
    }

    /// Guarda un tema nuevo. Devuelve su id; `check_contrast` dice si el texto se lee bien.
    pub fn save_theme(
        &self,
        name: String,
        tint_argb: u32,
        opacity: f32,
        border_argb: u32,
        text_argb: u32,
    ) -> Result<u64, CoreError> {
        if name.trim().is_empty() {
            return Err(CoreError::InvalidInput { detail: "el tema necesita un nombre".into() });
        }
        let mut state = lock(&self.state);
        let id = state.next_theme_id();
        state.themes.push(StoredTheme {
            id,
            name: name.trim().to_string(),
            tint_argb,
            opacity: opacity.clamp(0.0, 1.0),
            border_argb,
            text_argb,
        });
        Ok(id)
    }

    /// Crea o actualiza un tema por nombre y lo activa (para el tema Ambient del fondo).
    pub fn upsert_theme(
        &self,
        name: String,
        tint_argb: u32,
        opacity: f32,
        border_argb: u32,
        text_argb: u32,
    ) -> u64 {
        let mut state = lock(&self.state);
        let name = name.trim().to_string();
        if let Some(theme) = state.themes.iter_mut().find(|t| t.name == name) {
            theme.tint_argb = tint_argb;
            theme.opacity = opacity.clamp(0.0, 1.0);
            theme.border_argb = border_argb;
            theme.text_argb = text_argb;
            let id = theme.id;
            state.active_theme = Some(id);
            id
        } else {
            let id = state.next_theme_id();
            state.themes.push(StoredTheme {
                id,
                name,
                tint_argb,
                opacity: opacity.clamp(0.0, 1.0),
                border_argb,
                text_argb,
            });
            state.active_theme = Some(id);
            id
        }
    }

    pub fn apply_theme(&self, theme_id: u64) -> Result<(), CoreError> {
        let mut state = lock(&self.state);
        if state.themes.iter().any(|t| t.id == theme_id) {
            state.active_theme = Some(theme_id);
            Ok(())
        } else {
            Err(CoreError::NotFound { detail: format!("tema {theme_id} no existe") })
        }
    }

    pub fn active_theme(&self) -> Option<GlassThemeView> {
        let state = lock(&self.state);
        let id = state.active_theme?;
        state.themes.iter().find(|t| t.id == id).map(|t| state.theme_view(t))
    }

    /// Interpreta una orden en lenguaje natural. No cambia nada hasta `accept_proposal`.
    pub fn ask(&self, prompt: String, locale: String) -> Option<ProposalView> {
        let mut state = lock(&self.state);
        let visible: Vec<AppEntry> = state.apps.iter().filter(|a| state.is_visible(&a.package)).cloned().collect();
        let proposal = ai::propose(&prompt, &visible)?;
        let id = state.next_id;
        state.next_id += 1;
        let view = ProposalView {
            id,
            folder_key: proposal.folder.key().to_string(),
            folder_name: proposal.folder.label(&locale).to_string(),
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
            .ok_or_else(|| CoreError::NotFound { detail: format!("propuesta {id} no existe") })?;
        let (_, proposal) = state.pending.remove(index);
        let State { layout, .. } = &mut *state;
        Ok(ai::apply(layout, &proposal) as u32)
    }

    pub fn reject_proposal(&self, id: u64) -> Result<(), CoreError> {
        let mut state = lock(&self.state);
        let before = state.pending.len();
        state.pending.retain(|(pid, _)| *pid != id);
        if state.pending.len() == before {
            Err(CoreError::NotFound { detail: format!("propuesta {id} no existe") })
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

    /// Estado completo (carpetas, temas, apps ocultas) en JSON. La app lo guarda en su carpeta privada.
    pub fn export_state(&self) -> Result<String, CoreError> {
        let state = lock(&self.state);
        let snapshot = Snapshot {
            layout: state.layout.clone(),
            themes: state.themes.clone(),
            active_theme: state.active_theme,
            hidden: state.hidden.iter().cloned().collect(),
            settings: state.settings.clone(),
            folder_names: state.folder_names.clone(),
        };
        backup::export(&snapshot).map_err(|_| CoreError::Storage {
            detail: "no se pudo guardar el estado".into(),
        })
    }

    pub fn import_state(&self, json: String) -> Result<(), CoreError> {
        let snapshot = backup::import(&json).map_err(|e| match e {
            BackupError::Invalid => CoreError::InvalidInput { detail: "estado no válido".into() },
            BackupError::UnsupportedVersion(v) => CoreError::InvalidInput {
                detail: format!("versión de estado no soportada: {v}"),
            },
        })?;
        let mut state = lock(&self.state);
        state.layout = snapshot.layout;
        state.themes = if snapshot.themes.is_empty() { default_themes() } else { snapshot.themes };
        state.active_theme = snapshot.active_theme.or(Some(1));
        state.hidden = snapshot.hidden.into_iter().collect();
        state.settings = snapshot.settings;
        state.folder_names = snapshot.folder_names;
        Ok(())
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn info(package: &str, label: &str) -> AppInfo {
        AppInfo { package_name: package.into(), label: label.into(), android_category: None }
    }

    #[test]
    fn hidden_apps_leave_folders_and_drawer() {
        let launcher = Launcher::new();
        launcher.sync_apps(vec![info("com.whatsapp", "WhatsApp"), info("com.acme", "Acme")]);
        launcher.set_hidden("com.acme".into(), true).unwrap();
        assert_eq!(launcher.visible_apps().len(), 1);
        let folders = launcher.list_folders("es".into());
        assert!(folders.iter().all(|f| !f.packages.contains(&"com.acme".to_string())));
        launcher.set_hidden("com.acme".into(), false).unwrap();
        assert_eq!(launcher.visible_apps().len(), 2);
    }

    #[test]
    fn move_then_export_import_keeps_manual_folder() {
        let launcher = Launcher::new();
        launcher.sync_apps(vec![info("com.whatsapp", "WhatsApp")]);
        launcher.move_app("com.whatsapp".into(), "games".into()).unwrap();
        let json = launcher.export_state().unwrap();

        let restored = Launcher::new();
        restored.import_state(json).unwrap();
        restored.sync_apps(vec![info("com.whatsapp", "WhatsApp")]);
        let folders = restored.list_folders("es".into());
        assert_eq!(folders.len(), 1);
        assert_eq!(folders[0].key, "games");
    }

    #[test]
    fn saved_theme_can_be_applied() {
        let launcher = Launcher::new();
        let id = launcher.save_theme("Azul".into(), 0xFF00_3366, 0.6, 0x88FF_FFFF, 0xFFFF_FFFF).unwrap();
        launcher.apply_theme(id).unwrap();
        let active = launcher.active_theme().unwrap();
        assert_eq!(active.name, "Azul");
        assert!(active.active);
    }

    #[test]
    fn theme_needs_a_name_and_must_exist() {
        let launcher = Launcher::new();
        assert!(launcher.save_theme("  ".into(), 0, 0.5, 0, 0).is_err());
        assert!(launcher.apply_theme(999).is_err());
    }

    #[test]
    fn ai_proposal_only_changes_layout_when_accepted() {
        let launcher = Launcher::new();
        launcher.sync_apps(vec![info("com.airbnb.android", "Airbnb")]);
        launcher.move_app("com.airbnb.android".into(), "games".into()).unwrap();

        let proposal = launcher.ask("crea una carpeta para viajes".into(), "es".into()).unwrap();
        assert_eq!(proposal.folder_key, "travel");
        assert_eq!(proposal.packages, vec!["com.airbnb.android".to_string()]);
        assert_eq!(launcher.list_folders("es".into())[0].key, "games");

        assert_eq!(launcher.accept_proposal(proposal.id).unwrap(), 1);
        assert_eq!(launcher.list_folders("es".into())[0].key, "travel");
        assert!(launcher.accept_proposal(proposal.id).is_err());
    }

    #[test]
    fn rejected_proposal_changes_nothing() {
        let launcher = Launcher::new();
        launcher.sync_apps(vec![info("com.airbnb.android", "Airbnb")]);
        launcher.move_app("com.airbnb.android".into(), "games".into()).unwrap();
        let proposal = launcher.ask("viajes".into(), "es".into()).unwrap();
        launcher.reject_proposal(proposal.id).unwrap();
        assert_eq!(launcher.list_folders("es".into())[0].key, "games");
    }
}
