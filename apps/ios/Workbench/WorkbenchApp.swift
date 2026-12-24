import SwiftUI
import Screens

/// The Jyotish Workbench on iPhone and iPad: the shared Kotlin screens (apps/ui, WorkbenchApple) and the same encrypted chart file as on a computer.
@main struct WorkbenchApp: App {
    private let app = WorkbenchApple()
    var body: some Scene { WindowGroup { Screen(make: app.screen).ignoresSafeArea() } }
}
private struct Screen: UIViewControllerRepresentable {
    let make: () -> UIViewController
    func makeUIViewController(context: Context) -> UIViewController { make() }
    func updateUIViewController(_ c: UIViewController, context: Context) {}
}
