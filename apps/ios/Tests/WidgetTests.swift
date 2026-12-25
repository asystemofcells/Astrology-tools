import SwiftUI
import XCTest
@testable import Panchang

/// The file that Kotlin writes for the widget is the file that Swift reads, it covers the coming days without a gap, and each shape draws.
@MainActor final class WidgetTests: XCTestCase {
    func testTheWidgetHasTheAppsWords() throws {
        let f = try XCTUnwrap(GlanceFile.read(group), "the app has left no words for its widget. Folder: \(FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: group)?.path ?? "none"), in it: \((try? FileManager.default.contentsOfDirectory(atPath: FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: group)?.path ?? "/none")) ?? [])"); let now = Date.now; let g = try XCTUnwrap(f.at(now))
        XCTAssertFalse(g.tithi.isEmpty); XCTAssertFalse(g.rahu.isEmpty); XCTAssertEqual(g.place, "Indore"); XCTAssertNotNil(f.at(now + 2 * 86_400))
        for (a, b) in zip(f.moments, f.moments.dropFirst()) { XCTAssertEqual(a.until, b.from) }
        for dark in [false, true] { try draw("small\(dark ? "-dark" : "")", 158, 158, dark, SmallGlance(g: g)); try draw("medium\(dark ? "-dark" : "")", 338, 158, dark, MediumGlance(g: g, nakshatra: f.nakshatraLabel)) }
        try draw("small-low", 141, 141, false, SmallGlance(g: g)); try draw("medium-low", 292, 141, false, MediumGlance(g: g, nakshatra: f.nakshatraLabel))
        try draw("lock", 160, 72, false, LockGlance(g: g))
    }
    private func draw(_ name: String, _ w: CGFloat, _ h: CGFloat, _ dark: Bool, _ v: some View) throws {
        let r = ImageRenderer(content: v.padding(16).frame(width: w, height: h).background(Tone.ground).environment(\.colorScheme, dark ? .dark : .light)); r.scale = 3
        let i = try XCTUnwrap(r.uiImage); let a = XCTAttachment(image: i); a.name = "widget-" + name; a.lifetime = .keepAlways; add(a)
    }
}
