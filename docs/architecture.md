# Phantom Browser architecture

## Product direction

Phantom Browser targets Android and iOS. The shared application rules are written in Rust; page rendering is delegated to the operating system's supported web component:

- Android: Android WebView.
- iOS: WKWebView.

This avoids attempting to build a full HTML, CSS, JavaScript, and networking engine from scratch.

## Layers

1. **Rust core** (`crates/phantom-core`): address/search input resolution, tabs, navigation history, and bookmarks. Keep this layer platform-independent and unit-tested.
2. **Native platform adapters**: Kotlin/Android and Swift/iOS own the WebView, permissions, downloads, lifecycle, and platform UI integration.
3. **User interface**: a distinctive Phantom visual identity, with shared product behavior and platform-appropriate controls.
4. **Persistence**: later milestone for bookmarks, history, and tab state stored locally.

## Initial milestone

The first milestone is a compilable Rust workspace and tested navigation model. It is not yet a complete browser app: native shells, WebView rendering, persistent storage, privacy controls, and app packaging remain future work.

## Planned milestones

- [x] Rust workspace and core navigation model.
- [ ] Android application shell and WebView integration.
- [ ] iOS application shell and WKWebView integration.
- [ ] Rust-to-native bridge and shared UI actions.
- [ ] Persistent bookmarks and history.
- [ ] Private browsing controls, safe download handling, and security review.
- [ ] Automated Android/iOS build pipelines and release testing.

## Important implementation notes

- Never treat an arbitrary URL as trusted HTML.
- Use HTTPS by default for address-bar input.
- Keep platform permission prompts in native code.
- Do not claim private browsing or tracker protection until those features are implemented and tested.
- The app icon is intentionally not part of this initial source commit.
