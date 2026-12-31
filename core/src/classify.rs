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

    pub fn label(self, locale: &str) -> &'static str {
        if locale.to_lowercase().starts_with("es") {
            return match self {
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
            };
        }
        match self {
            FolderType::Communication => "Communication",
            FolderType::Social => "Social",
            FolderType::Photo => "Photos & video",
            FolderType::Games => "Games",
            FolderType::Productivity => "Productivity",
            FolderType::Shopping => "Shopping",
            FolderType::Finance => "Finance",
            FolderType::Health => "Health",
            FolderType::Travel => "Travel",
            FolderType::Tools => "Tools",
            FolderType::Other => "Other",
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
        &[
            "whatsapp", "telegram", "signal", "gmail", "mail", "outlook", "messenger", "sms", "mms",
            "dialer", "phone", "telefono", "teléfono", "teams", "slack", "zoom", "discord",
            "line", "wechat", "skype", "chat", "mensaje", "mensajer", "contact",
        ],
    ),
    (
        FolderType::Social,
        &[
            "instagram", "facebook", "tiktok", "twitter", "x.android", "reddit", "threads",
            "snapchat", "linkedin", "pinterest", "tumblr", "mastodon", "vk", "weibo",
            "goodreels", "reels", "social", "redes",
        ],
    ),
    (
        FolderType::Photo,
        &[
            "camera", "camara", "cámara", "foto", "photo", "gallery", "galeria", "galería",
            "netflix", "prime video", "twitch", "disney", "hbo", "max", "youtube", "videoplayer",
            "pocketfm", "spotify", "music", "musica", "música", "audio", "radio", "reproductor",
        ],
    ),
    (FolderType::Games, &[
        "game", "juego", "minecraft", "clash", "roblox", "epicgames", "lemuroid", "retrocat",
        "play", "xgames", "tournament", "stacked", "tcg", "chess", "pubg", "candy", "king",
    ]),
    (
        FolderType::Productivity,
        &[
            "docs", "sheets", "slides", "notion", "calendar", "calendario", "notes", "notas",
            "drive", "keep", "todoist", "office", "wps", "moffice", "chatgpt", "openai",
            "copilot", "gemini", "github", "gitlab", "computrabajo", "turnos", "glucora",
            "browser", "chrome", "brave", "firefox", "edge", "duckduckgo", "webtoon",
        ],
    ),
    (
        FolderType::Shopping,
        &["amazon", "shop", "ebay", "mercado", "temu", "aliexpress", "zalando", "qoo", "liteapks", "store"],
    ),
    (
        FolderType::Finance,
        &[
            "bank", "banco", "wallet", "paypal", "revolut", "bbva", "santander", "itau",
            "finance", "bizum", "pay", "pago", "cuenta", "tarjeta", "credit",
        ],
    ),
    (
        FolderType::Health,
        &["health", "salud", "fitness", "fitbit", "strava", "sleep", "calm", "pill", "runtastic", "sport", "deporte"],
    ),
    (
        FolderType::Travel,
        &["uber", "airbnb", "booking", "flight", "vuelo", "trip", "waze", "tripadvisor", "maps", "mapa", "viaje"],
    ),
    (
        FolderType::Tools,
        &[
            "settings", "ajustes", "calculator", "calculadora", "clock", "reloj", "files",
            "archivo", "explorer", "vpn", "flashlight", "linterna", "termux", "terminal",
            "download", "descarga", "cleaner", "bateria", "battery", "earphone", "cast",
            "chromecast", "simple", "app", "system", "sistema", "launcher",
        ],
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
