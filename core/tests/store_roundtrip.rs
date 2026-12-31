use mnumaster_core::ffi::{AppInfo, Launcher};

#[test]
fn sqlite_roundtrip_keeps_folders_themes_and_settings() {
    let path = std::env::temp_dir().join(format!("mnumaster_test_{}.db", std::process::id()));
    let _ = std::fs::remove_file(&path);
    let path_str = path.to_string_lossy().to_string();

    {
        let launcher = Launcher::open(path_str.clone()).unwrap();
        launcher.sync_apps(vec![AppInfo {
            package_name: "com.whatsapp".into(),
            label: "WhatsApp".into(),
            android_category: None,
        }]);
        launcher.move_app("com.whatsapp".into(), "games".into()).unwrap();
        launcher.set_setting("clock_small".into(), true).unwrap();
        launcher.rename_folder("games".into(), "Ocio".into()).unwrap();
        launcher.set_favorites(vec!["com.whatsapp".into()]).unwrap();
        launcher.set_private_pin("1234".into()).unwrap();
        assert!(launcher.verify_private_pin("1234".into()));
        assert!(!launcher.verify_private_pin("9999".into()));
        launcher.persist_to(path_str.clone()).unwrap();
    }

    {
        let launcher = Launcher::open(path_str.clone()).unwrap();
        let folders = launcher.list_folders("es".into());
        assert_eq!(folders.len(), 1);
        assert_eq!(folders[0].key, "games");
        assert_eq!(folders[0].name, "Ocio");
        assert!(launcher.settings().clock_small);
        assert_eq!(launcher.settings().favorites, vec!["com.whatsapp"]);
        assert!(launcher.has_private_pin());
        assert!(launcher.verify_private_pin("1234".into()));
    }

    let _ = std::fs::remove_file(&path);
}
