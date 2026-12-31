use crate::classify::{FolderType, classify};
use crate::folders::{AppEntry, Layout};

/// Propuesta de cambio. No modifica nada hasta que el usuario la acepta con `apply`.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Proposal {
    pub folder: FolderType,
    pub packages: Vec<String>,
    pub explanation: String,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum AiStatus {
    OnDevice,
    Rules,
    CloudDisabled,
}

const TOPICS: &[(FolderType, &[&str])] = &[
    (FolderType::Travel, &["viaje", "travel", "vacacion", "vuelo", "trip"]),
    (FolderType::Productivity, &["estudio", "estudi", "trabajo", "oficina", "work", "study", "productiv"]),
    (FolderType::Games, &["juego", "game"]),
    (FolderType::Social, &["redes", "social"]),
    (FolderType::Photo, &["foto", "video", "vídeo", "cámara", "camara"]),
    (FolderType::Shopping, &["compra", "shopping"]),
    (FolderType::Finance, &["dinero", "banco", "finanza", "finance", "pago"]),
    (FolderType::Health, &["salud", "deporte", "fitness", "health"]),
    (FolderType::Communication, &["mensaje", "chat", "comunicaci"]),
    (FolderType::Tools, &["herramienta", "utilidad"]),
];

/// Interpreta una orden como "pon mis apps de viajes juntas" y devuelve la propuesta.
/// Devuelve `None` si la orden no reconoce ningún tipo de carpeta.
pub fn propose(prompt: &str, apps: &[AppEntry]) -> Option<Proposal> {
    let text = prompt.to_lowercase();
    let folder = TOPICS
        .iter()
        .find(|(_, words)| words.iter().any(|w| text.contains(w)))?
        .0;
    let packages: Vec<String> = apps
        .iter()
        .filter(|a| classify(a.android_category, &a.package, &a.label).folder == folder)
        .map(|a| a.package.clone())
        .collect();
    let explanation = format!(
        "Juntar {} app(s) en la carpeta «{}».",
        packages.len(),
        folder.label("es")
    );
    Some(Proposal { folder, packages, explanation })
}

/// Aplica una propuesta aceptada por el usuario. Las apps quedan como asignación manual.
pub fn apply(layout: &mut Layout, proposal: &Proposal) -> usize {
    proposal
        .packages
        .iter()
        .filter(|p| layout.move_manual(p, proposal.folder))
        .count()
}

#[cfg(test)]
mod tests {
    use super::*;

    fn app(package: &str, label: &str, category: Option<i32>) -> AppEntry {
        AppEntry { package: package.into(), label: label.into(), android_category: category }
    }

    #[test]
    fn travel_order_proposes_travel_apps() {
        let apps = vec![app("com.airbnb.android", "Airbnb", None), app("com.whatsapp", "WhatsApp", None)];
        let p = propose("crea una carpeta para viajes", &apps).expect("propuesta");
        assert_eq!(p.folder, FolderType::Travel);
        assert_eq!(p.packages, vec!["com.airbnb.android".to_string()]);
    }

    #[test]
    fn unknown_order_proposes_nothing() {
        let apps = vec![app("com.whatsapp", "WhatsApp", None)];
        assert!(propose("hola, qué tal", &apps).is_none());
    }

    #[test]
    fn proposal_does_not_change_layout_until_applied() {
        let apps = vec![app("com.airbnb.android", "Airbnb", None)];
        let mut layout = Layout::new();
        layout.sync(&apps);
        let p = propose("apps de viajes", &apps).unwrap();
        assert_eq!(layout.assignment("com.airbnb.android").unwrap().folder, FolderType::Travel);
        let moved = apply(&mut layout, &p);
        assert_eq!(moved, 1);
    }

    #[test]
    fn applied_proposal_marks_apps_as_manual() {
        use crate::folders::Origin;
        let apps = vec![app("com.whatsapp", "WhatsApp", None)];
        let mut layout = Layout::new();
        layout.sync(&apps);
        let p = Proposal {
            folder: FolderType::Productivity,
            packages: vec!["com.whatsapp".into()],
            explanation: String::new(),
        };
        apply(&mut layout, &p);
        assert_eq!(layout.assignment("com.whatsapp").unwrap().origin, Origin::Manual);
    }
}
