use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord, Hash, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum FolderType {
    Communication,
    Social,
    Photo,
    Games,
    Productivity,
    Shopping,
    Finance,
    Health,
    Travel,
    Tools,
    Other,
}

impl FolderType {
    pub const ALL: [FolderType; 11] = [
        FolderType::Communication,
        FolderType::Social,
        FolderType::Photo,
        FolderType::Games,
        FolderType::Productivity,
        FolderType::Shopping,
        FolderType::Finance,
        FolderType::Health,
        FolderType::Travel,
        FolderType::Tools,
        FolderType::Other,
    ];

    pub fn key(self) -> &'static str {
        match self {
            FolderType::Communication => "communication",
            FolderType::Social => "social",
            FolderType::Photo => "photo",
            FolderType::Games => "games",
            FolderType::Productivity => "productivity",
            FolderType::Shopping => "shopping",
            FolderType::Finance => "finance",
            FolderType::Health => "health",
            FolderType::Travel => "travel",
            FolderType::Tools => "tools",
            FolderType::Other => "other",
        }
    }

    pub fn from_key(key: &str) -> Option<FolderType> {
        FolderType::ALL.into_iter().find(|f| f.key() == key)
    }

    pub fn label_es(self) -> &'static str {
        match self {
            FolderType::Communication => "Comunicación",
            FolderType::Social => "Redes sociales",
            FolderType::Photo => "Fotos y vídeo",
            FolderType::Games => "Juegos",
            FolderType::Productivity => "Productividad",
            FolderType::Shopping => "Compras",
            FolderType::Finance => "Finanzas",
            FolderType::Health => "Salud",
            FolderType::Travel => "Viajes",
            FolderType::Tools => "Herramientas",
            FolderType::Other => "Otras",
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Source {
    AndroidCategory,
    Keyword,
    Unknown,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct Classification {
    pub folder: FolderType,
    pub source: Source,
}

const KEYWORDS: &[(FolderType, &[&str])] = &[
    (
        FolderType::Communication,
        &["whatsapp", "telegram", "signal", "gmail", "mail", "messenger", "sms", "dialer", "teams", "slack", "zoom"],
    ),
    (
        FolderType::Social,
        &["instagram", "facebook", "tiktok", "twitter", "reddit", "threads", "snapchat", "linkedin", "pinterest"],
    ),
    (
        FolderType::Photo,
        &["camera", "foto", "photo", "gallery", "galeria", "galería", "netflix", "prime video", "twitch"],
    ),
    (FolderType::Games, &["game", "juego", "minecraft", "clash", "roblox"]),
    (
        FolderType::Productivity,
        &["docs", "sheets", "notion", "calendar", "calendario", "notes", "notas", "drive", "keep", "todoist", "office"],
    ),
    (
        FolderType::Shopping,
        &["amazon", "shop", "ebay", "mercado", "temu", "aliexpress", "zalando"],
    ),
    (
        FolderType::Finance,
        &["bank", "banco", "wallet", "paypal", "revolut", "bbva", "santander", "finance", "bizum"],
    ),
    (
        FolderType::Health,
        &["health", "salud", "fitness", "strava", "sleep", "calm", "pill", "runtastic"],
    ),
    (
        FolderType::Travel,
        &["uber", "airbnb", "booking", "flight", "vuelo", "trip", "waze", "tripadvisor", "maps"],
    ),
    (
        FolderType::Tools,
        &["settings", "ajustes", "calculator", "calculadora", "clock", "reloj", "files", "archivo", "vpn", "flashlight", "linterna"],
    ),
];

pub fn from_android_category(category: i32) -> Option<FolderType> {
    match category {
        0 => Some(FolderType::Games),
        2 | 3 => Some(FolderType::Photo),
        4 => Some(FolderType::Social),
        6 => Some(FolderType::Travel),
        7 => Some(FolderType::Productivity),
        8 => Some(FolderType::Tools),
        _ => None,
    }
}

pub fn classify(android_category: Option<i32>, package: &str, label: &str) -> Classification {
    if let Some(folder) = android_category.and_then(from_android_category) {
        return Classification { folder, source: Source::AndroidCategory };
    }
    let haystack = format!("{} {}", package, label).to_lowercase();
    for (folder, words) in KEYWORDS {
        if words.iter().any(|w| haystack.contains(w)) {
            return Classification { folder: *folder, source: Source::Keyword };
        }
    }
    Classification { folder: FolderType::Other, source: Source::Unknown }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn android_category_wins_over_keywords() {
        let c = classify(Some(0), "com.example.whatsapp", "Mi juego");
        assert_eq!(c.folder, FolderType::Games);
        assert_eq!(c.source, Source::AndroidCategory);
    }

    #[test]
    fn keyword_used_when_no_category() {
        let c = classify(None, "com.whatsapp", "WhatsApp");
        assert_eq!(c.folder, FolderType::Communication);
        assert_eq!(c.source, Source::Keyword);
    }

    #[test]
    fn unknown_app_goes_to_other() {
        let c = classify(Some(1), "com.acme.thing", "Thing");
        assert_eq!(c.folder, FolderType::Other);
        assert_eq!(c.source, Source::Unknown);
    }

    #[test]
    fn matching_is_case_insensitive() {
        let c = classify(None, "com.Acme", "INSTAGRAM Lite");
        assert_eq!(c.folder, FolderType::Social);
    }
}
