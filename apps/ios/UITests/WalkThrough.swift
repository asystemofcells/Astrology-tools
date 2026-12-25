import XCTest

/// Both apps as a new person meets them, in the simulator. Runs on an iPhone and on an iPad.
final class WalkThrough: XCTestCase {
    override func setUp() { continueAfterFailure = false }
    private func any(_ a: XCUIApplication, _ t: String) -> XCUIElement { a.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@ OR value CONTAINS %@", t, t)).firstMatch }
    private func see(_ a: XCUIApplication, _ t: String, _ wait: Double = 60) { if !any(a, t).waitForExistence(timeout: wait) { XCTFail("never saw '\(t)', only: " + a.descendants(matching: .any).allElementsBoundByIndex.prefix(80).map(\.label).filter { !$0.isEmpty }.joined(separator: " | ")) } }
    private func labels(_ a: XCUIApplication) -> String { "state \(a.state.rawValue): " + a.descendants(matching: .any).allElementsBoundByIndex.prefix(400).map(\.label).filter { !$0.isEmpty }.joined(separator: " | ").prefix(900) }
    private func tap(_ a: XCUIApplication, _ t: String) { see(a, t); any(a, t).coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap() }
    private func shot(_ n: String) { let s = XCTAttachment(screenshot: XCUIScreen.main.screenshot()); s.name = n; s.lifetime = .keepAlways; add(s) }

    func test1Panchang() {
        let a = XCUIApplication(); a.launchArguments = ["-AppleLanguages", "(en)"]; a.launch()
        see(a, "Your city"); shot("1-setup"); tap(a, "Indore"); tap(a, "Begin"); see(a, "Tithi now"); see(a, "Rahu Kaal"); shot("2-today")
        tap(a, "Dates"); see(a, "Monthly vratas"); shot("3-dates"); tap(a, "Family"); see(a, "Add a family member"); tap(a, "Guide"); see(a, "Ask what this means"); tap(a, "More"); see(a, "Contact an astrologer"); shot("4-more")
        tap(a, "Contact an astrologer"); see(a, "+91 93010 34842"); shot("5-contact"); tap(a, "Close"); tap(a, "Settings"); see(a, "Lunar months"); shot("6-settings")
        sleep(12)                    // the words for the widget are written in the background
        a.terminate(); a.launch(); see(a, "Tithi now")          // the city was kept
        
        // a tapped widget opens the page of its day: once with the app running, once from cold
        let link = URL(string: "shashwata-panchang://obs/diwali/2026-11-08/widget")!; XCUIDevice.shared.system.open(link)
        if !any(a, "8 November 2026").waitForExistence(timeout: 40) { let first = labels(a); let board = XCUIApplication(bundleIdentifier: "com.apple.springboard"); let ask = board.buttons["Open"].exists; if ask { board.buttons["Open"].tap() }; let after = any(a, "8 November 2026").waitForExistence(timeout: 20)
            XCTFail("the widget's address did not open its page. Asked by the system: \(ask), then seen: \(after). \(first)") }
        shot("7-from-the-widget"); a.terminate(); sleep(2); XCUIDevice.shared.system.open(link); _ = a.wait(for: .runningForeground, timeout: 30)
        if !any(a, "8 November 2026").waitForExistence(timeout: 60) { let first = labels(a); shot("8-cold"); XCUIDevice.shared.press(.home); a.activate(); sleep(10); XCTFail("from cold the widget's address did not open its page. \(first). After leaving and coming back: \(labels(a))") }
    }
    func test2Workbench() {
        let a = XCUIApplication(bundleIdentifier: "app.shashwata.workbench"); a.launchArguments = ["-AppleLanguages", "(en)"]; a.launch(); see(a, "Password again"); shot("wb-1-first")
        XCUIDevice.shared.press(.home); a.activate(); see(a, "Password again")
    }
}
