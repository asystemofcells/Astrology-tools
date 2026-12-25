import SwiftUI
import WidgetKit

/// The words the app has worked out for the coming weeks (apps/shared, Glances.file). The widget calculates nothing: it shows the moment that is now.
struct Glance: Codable, Hashable {
    let from, until: Int64
    let date, paksha, tithi, ends, rahuLabel, rahu: String
    let rahuNow: Bool
    let nakshatra, sun, nextLabel, next, nextId, nextDate, observance, place: String
    let tithiNumber: Int
    let spoken: String
}
struct GlanceFile: Codable {
    let version: Int, lang: String, made: Int64, moments: [Glance], stale, nakshatraLabel: String
    static func read(_ group: String) -> GlanceFile? {
        guard let dir = FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: group), let d = try? Data(contentsOf: dir.appendingPathComponent("glances.json")) else { return nil }
        return try? JSONDecoder().decode(GlanceFile.self, from: d)
    }
    func at(_ t: Date) -> Glance? { let ms = Int64(t.timeIntervalSince1970 * 1000); return moments.first { $0.from <= ms && ms < $0.until } }
}

private func tone(_ light: UInt32, _ dark: UInt32) -> Color {
    func part(_ h: UInt32, _ shift: UInt32) -> CGFloat { let v: UInt32 = (h >> shift) & 255; return CGFloat(v) / 255 }
    func ui(_ h: UInt32) -> UIColor { UIColor(red: part(h, 16), green: part(h, 8), blue: part(h, 0), alpha: 1) }
    return Color(uiColor: UIColor { $0.userInterfaceStyle == .dark ? ui(dark) : ui(light) })
}
/// The same tones as apps/ui Theme.kt
enum Tone {
    static let ground = tone(0xFBF3E4, 0x1A0F0C), text = tone(0x2A1A12, 0xF3E6D2), muted = tone(0x6E5544, 0xC2A98E), head = tone(0x7A1F1F, 0xF0B48A)
    static let accent = tone(0xB5420E, 0xF2A33A), line = tone(0xC8901E, 0xE8B64A), mark = tone(0xC2272D, 0xE8B64A), rule = tone(0xE0CBA6, 0x4A332A)
}

private struct Hairline: View {
    var body: some View { HStack(spacing: 4) { Rectangle().fill(Tone.mark).frame(width: 4, height: 4).rotationEffect(.degrees(45)); Rectangle().fill(Tone.line).frame(width: 46, height: 1) }.accessibilityHidden(true) }
}
/// The Moon of the tithi, lit from the right while it grows: the same drawing as MoonPhase in apps/ui.
struct Moon: View {
    let tithi: Int
    var body: some View {
        Canvas { g, size in
            let r = Double(min(size.width, size.height)) / 2 - 1, c = CGPoint(x: size.width / 2, y: size.height / 2)
            let phase: Double = (Double(tithi) - 0.5) * 12 * Double.pi / 180, waxing = phase <= Double.pi, k: Double = cos(phase)
            var lit = Path(); let n = 40
            let side: Double = waxing ? 1 : -1
            func at(_ i: Int, _ wide: Double) -> CGPoint { let a: Double = Double(i) / Double(n) * Double.pi; return CGPoint(x: Double(c.x) + side * wide * sin(a), y: Double(c.y) - r * cos(a)) }
            for i in 0...n { let p = at(i, r); if i == 0 { lit.move(to: p) } else { lit.addLine(to: p) } }
            for i in stride(from: n, through: 0, by: -1) { lit.addLine(to: at(i, k * r)) }
            lit.closeSubpath()
            let disc = Path(ellipseIn: CGRect(x: c.x - r, y: c.y - r, width: 2 * r, height: 2 * r))
            g.fill(disc, with: .color(Color(red: 0.29, green: 0.137, blue: 0.125))); g.fill(lit, with: .color(Color(red: 0.945, green: 0.89, blue: 0.72))); g.stroke(disc, with: .color(Tone.line), lineWidth: 1)
        }.accessibilityHidden(true)
    }
}

/// One question: what tithi is it, and when is Rahu Kaal. On a festival its name takes the large line.
struct SmallGlance: View {
    let g: Glance; var moon = false
    private var feast: String { String(g.observance.components(separatedBy: " · ")[0].components(separatedBy: ",")[0]) }
    /// Everything where it fits; on the smaller phones without the fortnight and the ending time, rather than in tiny letters.
    var body: some View {
        ViewThatFits(in: .vertical) { lines(true); lines(false) }.frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
            .accessibilityElement(children: .ignore).accessibilityLabel(g.spoken)
    }
    private var over: String { feast.isEmpty ? g.paksha : [g.paksha, g.tithi].filter { !$0.isEmpty }.joined(separator: " ") }
    private func lines(_ full: Bool) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            HStack(alignment: .top) {
                VStack(alignment: .leading, spacing: 2) { Text(g.date).font(.system(size: 12)).foregroundStyle(Tone.muted); if full && !over.isEmpty { Text(over).font(.system(size: 13)).foregroundStyle(Tone.head) } }
                if moon { Spacer(minLength: 0); Moon(tithi: g.tithiNumber).frame(width: 36, height: 36) }
            }
            Text(feast.isEmpty ? g.tithi : feast).font(.system(size: 22, design: .serif)).foregroundStyle(Tone.head).minimumScaleFactor(0.7).widgetAccentable()
            if full { Text(g.ends).font(.system(size: 12)).foregroundStyle(Tone.muted) }
            Hairline().padding(.vertical, 4)
            Text(g.rahuLabel).font(.system(size: 12)).foregroundStyle(g.rahuNow ? Tone.accent : Tone.muted)
            Text(g.rahu).font(.system(size: 15, weight: .medium)).foregroundStyle(Tone.text).minimumScaleFactor(0.7).widgetAccentable()
        }.lineLimit(1).minimumScaleFactor(0.85).fixedSize(horizontal: false, vertical: true)
    }
}
struct MediumGlance: View {
    let g: Glance; let nakshatra: String
    var body: some View {
        HStack(spacing: 14) {
            SmallGlance(g: g, moon: true)
            Rectangle().fill(Tone.rule).frame(width: 1)
            VStack(alignment: .leading, spacing: 2) {
                Text(nakshatra).font(.system(size: 12)).foregroundStyle(Tone.muted); Text(g.nakshatra).font(.system(size: 14)).foregroundStyle(Tone.text); Text(g.sun).font(.system(size: 12)).foregroundStyle(Tone.muted)
                Hairline().padding(.vertical, 4)
                Link(destination: URL(string: "shashwata-panchang://obs/\(g.nextId)/\(g.nextDate)/widget") ?? URL(string: "shashwata-panchang://today")!) {
                    VStack(alignment: .leading, spacing: 2) { Text(g.nextLabel).font(.system(size: 12)).foregroundStyle(Tone.muted); Text(g.next).font(.system(size: 14)).foregroundStyle(Tone.text).lineLimit(2).multilineTextAlignment(.leading) } }
                Spacer(minLength: 0); Text(g.place).font(.system(size: 11)).foregroundStyle(Tone.muted)
            }.lineLimit(1).minimumScaleFactor(0.7).frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
        }
    }
}
/// The Lock Screen: two short lines the system colours itself.
struct LockGlance: View {
    let g: Glance
    var body: some View { VStack(alignment: .leading) { Text(g.observance.isEmpty ? [g.paksha, g.tithi].filter { !$0.isEmpty }.joined(separator: " ") : g.observance).font(.headline); Text(g.rahuLabel); Text(g.rahu) }.lineLimit(1).minimumScaleFactor(0.7).frame(maxWidth: .infinity, alignment: .leading).accessibilityElement(children: .ignore).accessibilityLabel(g.spoken) }
}
