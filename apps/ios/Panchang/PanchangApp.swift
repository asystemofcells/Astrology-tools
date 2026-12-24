import SwiftUI
import WidgetKit
import Screens

let group = "group.app.shashwata.panchang"

/// The Panchang on iPhone and iPad. Every screen is the shared Kotlin one (apps/ui, PanchangApple); Swift starts it, passes on what a widget or a
/// reminder opened, and tells the widgets when their words have changed.
@main struct PanchangApp: App {
    private let app = PanchangApple(group: group, reloadWidgets: { WidgetCenter.shared.reloadAllTimelines() })
    var body: some Scene {
        WindowGroup { Screen(make: app.screen).ignoresSafeArea().onOpenURL { app.openKey(key: $0.absoluteString) } }
    }
}
private struct Screen: UIViewControllerRepresentable {
    let make: () -> UIViewController
    func makeUIViewController(context: Context) -> UIViewController { make() }
    func updateUIViewController(_ c: UIViewController, context: Context) {}
}
