use std::collections::{BTreeMap, BTreeSet};
use std::path::Path;

use rusqlite::{Connection, OptionalExtension, params};

use crate::backup::{LauncherSettings, StoredTheme};
use crate::classify::FolderType;
use crate::ffi::State;
use crate::folders::{Assignment, Layout, Origin};

fn init_schema(conn: &Connection) -> Result<(), rusqlite::Error> {
    conn.execute_batch(
        "CREATE TABLE IF NOT EXISTS apps (
            package TEXT PRIMARY KEY,
            label TEXT NOT NULL,
            category INTEGER
         );
         CREATE TABLE IF NOT EXISTS assignments (
            package TEXT PRIMARY KEY,
            folder TEXT NOT NULL,
            origin TEXT NOT NULL
         );
         CREATE TABLE IF NOT EXISTS themes (
            id INTEGER PRIMARY KEY,
            name TEXT NOT NULL,
            tint_argb INTEGER NOT NULL,
            opacity REAL NOT NULL,
            border_argb INTEGER NOT NULL,
            text_argb INTEGER NOT NULL
         );
         CREATE TABLE IF NOT EXISTS meta (
            key TEXT PRIMARY KEY,
            value TEXT NOT NULL
         );",
    )
}

fn get_meta(conn: &Connection, key: &str) -> Result<Option<String>, rusqlite::Error> {
    conn.query_row("SELECT value FROM meta WHERE key = ?1", params![key], |row| row.get(0))
        .optional()
}

fn set_meta(conn: &Connection, key: &str, value: &str) -> Result<(), rusqlite::Error> {
    conn.execute(
        "INSERT INTO meta (key, value) VALUES (?1, ?2)
         ON CONFLICT(key) DO UPDATE SET value = excluded.value",
        params![key, value],
    )?;
    Ok(())
}

pub(crate) fn load_from(path: &str, state: &mut State) -> Result<(), String> {
    let conn = Connection::open(Path::new(path)).map_err(|e| e.to_string())?;
    init_schema(&conn).map_err(|e| e.to_string())?;

    let mut apps = Vec::new();
    let mut stmt = conn.prepare("SELECT package, label, category FROM apps").map_err(|e| e.to_string())?;
    let rows = stmt.query_map([], |row| {
        Ok(crate::folders::AppEntry {
            package: row.get(0)?,
            label: row.get(1)?,
            android_category: row.get(2)?,
        })
    }).map_err(|e| e.to_string())?;
    for row in rows { apps.push(row.map_err(|e| e.to_string())?); }
    drop(stmt);

    let mut assignments = BTreeMap::new();
    let mut stmt = conn.prepare("SELECT package, folder, origin FROM assignments").map_err(|e| e.to_string())?;
    let rows = stmt.query_map([], |row| {
        let folder: String = row.get(1)?;
        let origin: String = row.get(2)?;
        Ok((row.get::<_, String>(0)?, folder, origin))
    }).map_err(|e| e.to_string())?;
    for row in rows {
        let (package, folder, origin) = row.map_err(|e| e.to_string())?;
        if let (Some(f), Some(o)) = (FolderType::from_key(&folder), match origin.as_str() {
            "auto" => Some(Origin::Auto),
            "manual" => Some(Origin::Manual),
            _ => None,
        }) {
            assignments.insert(package, Assignment { folder: f, origin: o });
        }
    }
    drop(stmt);

    let mut themes = Vec::new();
    let mut stmt = conn.prepare("SELECT id, name, tint_argb, opacity, border_argb, text_argb FROM themes ORDER BY id")
        .map_err(|e| e.to_string())?;
    let rows = stmt.query_map([], |row| {
        Ok(StoredTheme {
            id: row.get::<_, i64>(0)? as u64,
            name: row.get(1)?,
            tint_argb: row.get(2)?,
            opacity: row.get(3)?,
            border_argb: row.get(4)?,
            text_argb: row.get(5)?,
        })
    }).map_err(|e| e.to_string())?;
    for row in rows { themes.push(row.map_err(|e| e.to_string())?); }
    drop(stmt);

    let active_theme = get_meta(&conn, "active_theme")
        .map_err(|e| e.to_string())?
        .and_then(|v| v.parse::<u64>().ok());
    let hidden: BTreeSet<String> = get_meta(&conn, "hidden")
        .map_err(|e| e.to_string())?
        .and_then(|v| serde_json::from_str(&v).ok())
        .unwrap_or_default();
    let settings: LauncherSettings = get_meta(&conn, "settings")
        .map_err(|e| e.to_string())?
        .and_then(|v| serde_json::from_str(&v).ok())
        .unwrap_or_default();
    let folder_names: BTreeMap<String, String> = get_meta(&conn, "folder_names")
        .map_err(|e| e.to_string())?
        .and_then(|v| serde_json::from_str(&v).ok())
        .unwrap_or_default();

    state.apps = apps;
    state.layout = Layout { assignments };
    let mut merged = crate::ffi::default_themes();
    for theme in themes {
        if let Some(slot) = merged.iter_mut().find(|t| t.id == theme.id) {
            *slot = theme;
        } else {
            merged.push(theme);
        }
    }
    state.themes = merged;
    state.active_theme = active_theme.or(Some(1));
    state.hidden = hidden;
    state.settings = settings;
    state.folder_names = folder_names;
    Ok(())
}

pub(crate) fn save_to(path: &str, state: &State) -> Result<(), String> {
    let mut conn = Connection::open(Path::new(path)).map_err(|e| e.to_string())?;
    init_schema(&conn).map_err(|e| e.to_string())?;
    let tx = conn.transaction().map_err(|e| e.to_string())?;

    tx.execute("DELETE FROM apps", []).map_err(|e| e.to_string())?;
    {
        let mut stmt = tx.prepare("INSERT INTO apps (package, label, category) VALUES (?1, ?2, ?3)")
            .map_err(|e| e.to_string())?;
        for app in &state.apps {
            stmt.execute(params![app.package, app.label, app.android_category])
                .map_err(|e| e.to_string())?;
        }
    }
    tx.execute("DELETE FROM assignments", []).map_err(|e| e.to_string())?;
    {
        let mut stmt = tx.prepare("INSERT INTO assignments (package, folder, origin) VALUES (?1, ?2, ?3)")
            .map_err(|e| e.to_string())?;
        for (package, assignment) in state.layout.assignments() {
            let origin = match assignment.origin {
                Origin::Auto => "auto",
                Origin::Manual => "manual",
            };
            stmt.execute(params![package, assignment.folder.key(), origin])
                .map_err(|e| e.to_string())?;
        }
    }
    tx.execute("DELETE FROM themes", []).map_err(|e| e.to_string())?;
    {
        let mut stmt = tx.prepare(
            "INSERT INTO themes (id, name, tint_argb, opacity, border_argb, text_argb) VALUES (?1, ?2, ?3, ?4, ?5, ?6)",
        ).map_err(|e| e.to_string())?;
        for theme in &state.themes {
            stmt.execute(params![
                theme.id as i64, theme.name, theme.tint_argb as i64,
                theme.opacity as f64, theme.border_argb as i64, theme.text_argb as i64,
            ]).map_err(|e| e.to_string())?;
        }
    }
    if let Some(id) = state.active_theme {
        set_meta(&tx, "active_theme", &id.to_string()).map_err(|e| e.to_string())?;
    }
    set_meta(&tx, "hidden", &serde_json::to_string(&state.hidden).unwrap_or_else(|_| "[]".into()))
        .map_err(|e| e.to_string())?;
    set_meta(&tx, "settings", &serde_json::to_string(&state.settings).map_err(|e| e.to_string())?)
        .map_err(|e| e.to_string())?;
    set_meta(&tx, "folder_names", &serde_json::to_string(&state.folder_names).map_err(|e| e.to_string())?)
        .map_err(|e| e.to_string())?;
    tx.commit().map_err(|e| e.to_string())
}
