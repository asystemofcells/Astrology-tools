import SwiftUI
import WidgetKit

private let group = "group.app.shashwata.panchang"

struct Moment: TimelineEntry { let date: Date; let glance: Glance?; let note: String; let nakshatra: String }

struct Provider: TimelineProvider {
    /// Shown for an instant and in the gallery before the app has been opened.
    private var sample: Moment { let hi = Locale.preferredLanguages.first?.hasPrefix("hi") == true
        return Moment(date: .now, glance: Glance(from: 0, until: 0, date: hi ? "गुरु 10 दिस॰" : "Thu 10 Dec", paksha: hi ? "शुक्ल" : "Shukla", tithi: hi ? "द्वितीया" : "Dwitiya", ends: hi ? "11:23 AM, 11 दिस॰ तक" : "until 11:23 AM, 11 Dec", rahuLabel: hi ? "राहु काल" : "Rahu Kaal", rahu: "1:40 – 3:00 PM", rahuNow: false, nakshatra: hi ? "मूल, 11:57 PM तक" : "Mula, until 11:57 PM",
            sun: hi ? "सूर्योदय 6:55 AM · सूर्यास्त 5:42 PM" : "Sunrise 6:55 AM · Sunset 5:42 PM", nextLabel: hi ? "आगे" : "Next", next: hi ? "20 दिस॰ · एकादशी · मोक्षदा" : "20 Dec · Ekadashi · Mokshada", nextId: "", nextDate: "", observance: "", place: hi ? "इन्दौर" : "Indore", tithiNumber: 2, spoken: ""), note: "", nakshatra: hi ? "नक्षत्र" : "Nakshatra") }
    func placeholder(in context: Context) -> Moment { sample }
    func getSnapshot(in context: Context, completion: @escaping (Moment) -> Void) { completion(entries().first { $0.glance != nil } ?? (context.isPreview ? sample : entries()[0])) }
    /// One entry for every change of words in the next days, then "open to update" for the time after the last one that is known.
    func getTimeline(in context: Context, completion: @escaping (Timeline<Moment>) -> Void) { let e = entries(); completion(Timeline(entries: e, policy: .after(e.count > 1 ? e[e.count - 1].date : .now + 6 * 3600))) }
    private func entries() -> [Moment] {
        let setup = Locale.preferredLanguages.first?.hasPrefix("hi") == true ? "अपना शहर चुनें" : "Choose your city"
        guard let f = GlanceFile.read(group) else { return [Moment(date: .now, glance: nil, note: setup, nakshatra: "")] }
        let now = Int64(Date.now.timeIntervalSince1970 * 1000), ahead = f.moments.filter { $0.until > now }.prefix(40)
        guard let last = ahead.last else { return [Moment(date: .now, glance: nil, note: f.stale, nakshatra: "")] }
        return ahead.map { Moment(date: max(.now, Date(timeIntervalSince1970: Double($0.from) / 1000)), glance: $0, note: "", nakshatra: f.nakshatraLabel) } + [Moment(date: Date(timeIntervalSince1970: Double(last.until) / 1000), glance: nil, note: f.stale, nakshatra: "")]
    }
}

struct TodayView: View {
    @Environment(\.widgetFamily) private var family
    let m: Moment
    var body: some View {
        Group {
            if let g = m.glance {
                switch family {
                case .systemSmall: SmallGlance(g: g)
                case .accessoryRectangular: LockGlance(g: g)
                case .accessoryInline: Text([g.tithi, g.rahuLabel + " " + g.rahu].joined(separator: " · "))
                default: MediumGlance(g: g, nakshatra: m.nakshatra)
                }
            } else { Text(m.note).font(.system(size: 15)).foregroundStyle(Tone.head).multilineTextAlignment(.center) }
        }.widgetURL(URL(string: "shashwata-panchang://today")).modifier(Ground())
    }
}
private struct Ground: ViewModifier {
    func body(content: Content) -> some View {
        if #available(iOS 17.0, *) { content.containerBackground(Tone.ground, for: .widget) } else { content.padding().frame(maxWidth: .infinity, maxHeight: .infinity).background(Tone.ground) }
    }
}
@main struct TodayWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "today", provider: Provider()) { TodayView(m: $0) }
            .configurationDisplayName(LocalizedStringKey("widget_name")).description(LocalizedStringKey("widget_p"))
            .supportedFamilies([.systemSmall, .systemMedium, .accessoryRectangular, .accessoryInline])
    }
}
