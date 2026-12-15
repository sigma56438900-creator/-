//! Platform-independent browser state for Phantom Browser.
//!
//! Page rendering is provided by the native Android WebView and iOS WKWebView
//! layers. This crate owns shared navigation, tab, history, and bookmark logic.

#![forbid(unsafe_code)]

/// A normalized web address or a search URL.
pub fn resolve_input(input: &str) -> String {
    let value = input.trim();
    if value.is_empty() {
        return String::new();
    }

    if value.chars().any(char::is_whitespace) || !value.contains('.') {
        return format!(
            "https://duckduckgo.com/?q={}",
            percent_encode(value)
        );
    }

    if value.starts_with("https://") || value.starts_with("http://") {
        value.to_owned()
    } else {
        format!("https://{value}")
    }
}

fn percent_encode(value: &str) -> String {
    let mut encoded = String::new();
    for byte in value.bytes() {
        if byte.is_ascii_alphanumeric() || matches!(byte, b'-' | b'_' | b'.' | b'~') {
            encoded.push(byte as char);
        } else {
            encoded.push_str(&format!("%{byte:02X}"));
        }
    }
    encoded
}

/// One browser tab and its back/forward navigation history.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Tab {
    id: u64,
    history: Vec<String>,
    current_index: Option<usize>,
}

impl Tab {
    pub fn new(id: u64) -> Self {
        Self { id, history: Vec::new(), current_index: None }
    }

    pub fn id(&self) -> u64 { self.id }

    pub fn current_url(&self) -> Option<&str> {
        self.current_index
            .and_then(|index| self.history.get(index))
            .map(String::as_str)
    }

    pub fn can_go_back(&self) -> bool {
        self.current_index.is_some_and(|index| index > 0)
    }

    pub fn can_go_forward(&self) -> bool {
        self.current_index
            .is_some_and(|index| index + 1 < self.history.len())
    }

    pub fn navigate(&mut self, input: &str) -> Option<&str> {
        let url = resolve_input(input);
        if url.is_empty() { return self.current_url(); }

        if let Some(index) = self.current_index {
            self.history.truncate(index + 1);
        }
        self.history.push(url);
        self.current_index = Some(self.history.len() - 1);
        self.current_url()
    }

    pub fn back(&mut self) -> Option<&str> {
        if self.can_go_back() {
            self.current_index = self.current_index.map(|index| index - 1);
        }
        self.current_url()
    }

    pub fn forward(&mut self) -> Option<&str> {
        if self.can_go_forward() {
            self.current_index = self.current_index.map(|index| index + 1);
        }
        self.current_url()
    }

    pub fn visited_urls(&self) -> &[String] { &self.history }
}

/// Shared browser state. Platform UI and WebView instances live in native apps.
#[derive(Debug, Clone)]
pub struct BrowserCore {
    tabs: Vec<Tab>,
    active_tab: usize,
    next_tab_id: u64,
    bookmarks: Vec<String>,
}

impl Default for BrowserCore {
    fn default() -> Self { Self::new() }
}

impl BrowserCore {
    pub fn new() -> Self {
        Self {
            tabs: vec![Tab::new(1)],
            active_tab: 0,
            next_tab_id: 2,
            bookmarks: Vec::new(),
        }
    }

    pub fn tabs(&self) -> &[Tab] { &self.tabs }

    pub fn active_tab(&self) -> &Tab { &self.tabs[self.active_tab] }

    pub fn active_tab_mut(&mut self) -> &mut Tab {
        &mut self.tabs[self.active_tab]
    }

    pub fn create_tab(&mut self) -> u64 {
        let id = self.next_tab_id;
        self.next_tab_id += 1;
        self.tabs.push(Tab::new(id));
        self.active_tab = self.tabs.len() - 1;
        id
    }

    pub fn close_active_tab(&mut self) -> bool {
        if self.tabs.len() == 1 { return false; }
        self.tabs.remove(self.active_tab);
        if self.active_tab >= self.tabs.len() {
            self.active_tab = self.tabs.len() - 1;
        }
        true
    }

    pub fn switch_tab(&mut self, id: u64) -> bool {
        if let Some(index) = self.tabs.iter().position(|tab| tab.id() == id) {
            self.active_tab = index;
            true
        } else {
            false
        }
    }

    pub fn add_bookmark(&mut self, input: &str) -> bool {
        let url = resolve_input(input);
        if url.is_empty() || self.bookmarks.contains(&url) { return false; }
        self.bookmarks.push(url);
        true
    }

    pub fn bookmarks(&self) -> &[String] { &self.bookmarks }

    pub fn remove_bookmark(&mut self, url: &str) -> bool {
        if let Some(index) = self.bookmarks.iter().position(|item| item == url) {
            self.bookmarks.remove(index);
            true
        } else {
            false
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn resolves_addresses_and_searches() {
        assert_eq!(resolve_input("example.com"), "https://example.com");
        assert_eq!(resolve_input("https://example.com"), "https://example.com");
        assert_eq!(
            resolve_input("rust browser"),
            "https://duckduckgo.com/?q=rust%20browser"
        );
        assert_eq!(resolve_input(""), "");
    }

    #[test]
    fn supports_back_forward_and_branching_history() {
        let mut tab = Tab::new(1);
        tab.navigate("one.example");
        tab.navigate("two.example");
        assert_eq!(tab.back(), Some("https://one.example"));
        assert_eq!(tab.forward(), Some("https://two.example"));
        tab.back();
        tab.navigate("three.example");
        assert!(!tab.can_go_forward());
        assert_eq!(tab.current_url(), Some("https://three.example"));
    }

    #[test]
    fn manages_tabs_and_bookmarks() {
        let mut browser = BrowserCore::new();
        let first = browser.active_tab().id();
        let second = browser.create_tab();
        assert_ne!(first, second);
        assert!(browser.switch_tab(first));
        assert!(browser.close_active_tab());
        assert_eq!(browser.tabs().len(), 1);
        assert!(browser.add_bookmark("example.com"));
        assert!(!browser.add_bookmark("https://example.com"));
        assert_eq!(browser.bookmarks().len(), 1);
    }
}
