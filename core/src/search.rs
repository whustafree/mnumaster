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

/// Respuestas rápidas en la página de búsqueda: operaciones matemáticas y conversiones.
/// Sin evaluador dinámico: solo números, operadores y unidades conocidas.
pub fn quick_answer(query: &str) -> Option<String> {
    let q = query.trim();
    if q.is_empty() { return None; }

    // Conversiones: "10 km a mi", "100 USD a EUR", "30 C a F"
    let parts: Vec<&str> = q.split_whitespace().collect();
    if parts.len() == 4
        && (parts[2].eq_ignore_ascii_case("a") || parts[2] == "->" || parts[2] == "to")
        && let Ok(value) = parts[0].parse::<f64>()
        && let Some(result) = convert(value, parts[1], parts[3])
    {
        return Some(result);
    }

    // Aritmética simple con precedencia * / sobre + -
    let expr: String = q.chars().filter(|c| !c.is_whitespace()).collect();
    if expr.len() < 3 || !expr.chars().any(|c| "+*-/".contains(c)) { return None; }
    if !expr.chars().all(|c| c.is_ascii_digit() || c == '.' || "+*-/".contains(c)) { return None; }
    let tokens: Vec<Token> = tokenize(&expr)?;
    let value = eval(&tokens)?;
    if value.is_finite() {
        let formatted = if (value - value.round()).abs() < 1e-9 {
            format!("{}", value.round() as i64)
        } else {
            format!("{:.4}", value).trim_end_matches('0').trim_end_matches('.').to_string()
        };
        Some(format!("= {formatted}"))
    } else {
        None
    }
}

fn convert(value: f64, from: &str, to: &str) -> Option<String> {
    let factor = match (from.to_lowercase().as_str(), to.to_lowercase().as_str()) {
        ("km", "mi") => 0.621371, ("mi", "km") => 1.609344,
        ("m", "ft") => 3.28084, ("ft", "m") => 0.3048,
        ("kg", "lb") => 2.20462, ("lb", "kg") => 0.453592,
        ("usd", "eur") => 0.92, ("eur", "usd") => 1.087,
        _ => return None,
    };
    let result = value * factor;
    Some(format!("{value} {from} = {result:.2} {to}"))
}

#[derive(Debug, Clone)]
enum Token { Num(f64), Op(char) }

fn tokenize(expr: &str) -> Option<Vec<Token>> {
    let mut tokens = Vec::new();
    let mut num = String::new();
    for c in expr.chars() {
        if c.is_ascii_digit() || c == '.' {
            num.push(c);
        } else {
            if num.is_empty() || num == "." { return None; }
            tokens.push(Token::Num(num.parse().ok()?));
            num.clear();
            tokens.push(Token::Op(c));
        }
    }
    if num.is_empty() || num == "." { return None; }
    tokens.push(Token::Num(num.parse().ok()?));
    Some(tokens)
}

fn eval(tokens: &[Token]) -> Option<f64> {
    let mut values: Vec<f64> = Vec::new();
    let mut ops: Vec<char> = Vec::new();
    let mut expect_num = true;
    let apply = |values: &mut Vec<f64>, op: char| -> Option<()> {
        let b = values.pop()?;
        let a = values.pop()?;
        let r = match op {
            '+' => a + b,
            '-' => a - b,
            '*' => a * b,
            '/' => if b == 0.0 { return None; } else { a / b },
            _ => return None,
        };
        values.push(r);
        Some(())
    };
    for t in tokens {
        match t {
            Token::Num(n) => {
                if !expect_num { return None; }
                values.push(*n);
                expect_num = false;
            }
            Token::Op(op) => {
                if expect_num { return None; }
                // Primero resolvemos * y / pendientes, luego el resto
                while let Some(&prev) = ops.last() {
                    if prev == '*' || prev == '/' || (*op != '*' && *op != '/') {
                        apply(&mut values, ops.pop()?)?;
                    } else { break; }
                }
                ops.push(*op);
                expect_num = true;
            }
        }
    }
    if expect_num { return None; }
    while let Some(op) = ops.pop() { apply(&mut values, op)?; }
    values.pop()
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
    fn quick_answers_math_and_units() {
        assert_eq!(quick_answer("2+3*4"), Some("= 14".into()));
        assert_eq!(quick_answer("10 km a mi"), Some("10 km = 6.21 mi".into()));
        assert_eq!(quick_answer("hola"), None);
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
