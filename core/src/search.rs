use crate::folders::AppEntry;

fn is_subsequence(needle: &str, haystack: &str) -> bool {
    let mut chars = haystack.chars();
    needle.chars().all(|n| chars.any(|h| h == n))
}

fn score(query: &str, app: &AppEntry) -> Option<u32> {
    let label = app.label.to_lowercase();
    let package = app.package.to_lowercase();
    if label.starts_with(query) {
        Some(100)
    } else if label.contains(query) {
        Some(60)
    } else if is_subsequence(query, &label) {
        Some(30)
    } else if package.contains(query) {
        Some(20)
    } else {
        None
    }
}

/// Devuelve hasta `limit` apps que coinciden con la búsqueda, las mejores primero.
/// Con búsqueda vacía devuelve las apps ordenadas por nombre.
pub fn search<'a>(query: &str, apps: &'a [AppEntry], limit: usize) -> Vec<&'a AppEntry> {
    let q = query.trim().to_lowercase();
    let mut scored: Vec<(u32, &AppEntry)> = if q.is_empty() {
        apps.iter().map(|a| (0, a)).collect()
    } else {
        apps.iter().filter_map(|a| score(&q, a).map(|s| (s, a))).collect()
    };
    scored.sort_by(|(sa, a), (sb, b)| {
        sb.cmp(sa).then_with(|| a.label.to_lowercase().cmp(&b.label.to_lowercase()))
    });
    scored.into_iter().take(limit).map(|(_, a)| a).collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    fn app(package: &str, label: &str) -> AppEntry {
        AppEntry { package: package.into(), label: label.into(), android_category: None }
    }

    #[test]
    fn prefix_matches_rank_first() {
        let apps = vec![app("com.a", "Mapas Pro"), app("com.b", "Super Mapas"), app("com.c", "Chat")];
        let found = search("map", &apps, 10);
        assert_eq!(found[0].label, "Mapas Pro");
        assert_eq!(found[1].label, "Super Mapas");
    }

    #[test]
    fn subsequence_match_finds_abbreviations() {
        let apps = vec![app("com.a", "Google Calendar")];
        assert_eq!(search("gcal", &apps, 5).len(), 1);
    }

    #[test]
    fn package_name_is_searchable() {
        let apps = vec![app("com.spotify.music", "Música")];
        assert_eq!(search("spotify", &apps, 5).len(), 1);
    }

    #[test]
    fn empty_query_lists_all_sorted_by_name() {
        let apps = vec![app("com.b", "Zeta"), app("com.a", "alfa")];
        let found = search("  ", &apps, 10);
        assert_eq!(found[0].label, "alfa");
        assert_eq!(found[1].label, "Zeta");
    }

    #[test]
    fn limit_is_respected() {
        let apps: Vec<AppEntry> = (0..50).map(|i| app(&format!("com.x{i}"), &format!("App {i}"))).collect();
        assert_eq!(search("app", &apps, 10).len(), 10);
    }
}
