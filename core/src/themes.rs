/// Mínimo de contraste WCAG 2.x para texto normal.
pub const MIN_CONTRAST: f64 = 4.5;

const WHITE: u32 = 0xFFFF_FFFF;
const BLACK: u32 = 0xFF00_0000;

#[derive(Debug, Clone, Copy, PartialEq)]
pub struct ContrastCheck {
    /// Peor contraste entre el texto y el cristal, sobre fondo claro y oscuro.
    pub ratio: f64,
    pub passes: bool,
    /// Color de texto ARGB sugerido, blanco o negro, con más contraste.
    pub suggested_text_argb: u32,
}

fn rgb(argb: u32) -> (u8, u8, u8) {
    (((argb >> 16) & 0xFF) as u8, ((argb >> 8) & 0xFF) as u8, (argb & 0xFF) as u8)
}

/// Mezcla el tinte del cristal sobre un fondo con la opacidad indicada.
fn glass_over(tint_argb: u32, backdrop_argb: u32, opacity: f32) -> (u8, u8, u8) {
    let a = opacity.clamp(0.0, 1.0) as f64;
    let (tr, tg, tb) = rgb(tint_argb);
    let (br, bg, bb) = rgb(backdrop_argb);
    let mix = |t: u8, b: u8| (t as f64 * a + b as f64 * (1.0 - a)).round() as u8;
    (mix(tr, br), mix(tg, bg), mix(tb, bb))
}

fn relative_luminance((r, g, b): (u8, u8, u8)) -> f64 {
    let lin = |c: u8| {
        let c = c as f64 / 255.0;
        if c <= 0.03928 { c / 12.92 } else { ((c + 0.055) / 1.055).powf(2.4) }
    };
    0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
}

pub fn contrast_ratio(a: (u8, u8, u8), b: (u8, u8, u8)) -> f64 {
    let (la, lb) = (relative_luminance(a), relative_luminance(b));
    let (hi, lo) = if la > lb { (la, lb) } else { (lb, la) };
    (hi + 0.05) / (lo + 0.05)
}

fn worst_ratio(text_argb: u32, tint_argb: u32, opacity: f32) -> f64 {
    let text = rgb(text_argb);
    [WHITE, BLACK]
        .into_iter()
        .map(|backdrop| contrast_ratio(text, glass_over(tint_argb, backdrop, opacity)))
        .fold(f64::INFINITY, f64::min)
}

pub fn check_contrast(text_argb: u32, tint_argb: u32, opacity: f32) -> ContrastCheck {
    let ratio = worst_ratio(text_argb, tint_argb, opacity);
    let suggested = if worst_ratio(BLACK, tint_argb, opacity) >= worst_ratio(WHITE, tint_argb, opacity) {
        BLACK
    } else {
        WHITE
    };
    ContrastCheck {
        ratio,
        passes: ratio >= MIN_CONTRAST,
        suggested_text_argb: suggested,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn black_on_white_is_maximum_contrast() {
        let r = contrast_ratio((0, 0, 0), (255, 255, 255));
        assert!((r - 21.0).abs() < 0.01);
    }

    #[test]
    fn white_text_on_dark_glass_passes() {
        let check = check_contrast(WHITE, 0xFF10_1030, 0.6);
        assert!(check.passes);
        assert_eq!(check.suggested_text_argb, WHITE);
    }

    #[test]
    fn light_grey_on_white_glass_fails_and_suggests_black() {
        let check = check_contrast(0xFFCCCCCC, 0xFFFFFFFF, 0.9);
        assert!(!check.passes);
        assert_eq!(check.suggested_text_argb, BLACK);
    }

    #[test]
    fn low_opacity_glass_is_checked_on_both_backdrops() {
        // Con poca opacidad el cristal deja ver el fondo oscuro: el negro falla.
        let check = check_contrast(BLACK, 0xFFFFFFFF, 0.2);
        assert!(!check.passes);
    }

    #[test]
    fn opacity_is_clamped() {
        let a = check_contrast(WHITE, 0xFF000000, 5.0);
        let b = check_contrast(WHITE, 0xFF000000, 1.0);
        assert_eq!(a, b);
    }
}
