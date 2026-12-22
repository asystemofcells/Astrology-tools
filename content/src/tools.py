#!/usr/bin/env python3
"""Source of content/tools.json: strings for the online tools. English and Hindi drafted (review pending); bn and or fall back to English
with a visible notice until native-speaker text exists (native-pending). Run: python3 content/src/tools.py"""
import json, os
def L(en, hi): return {"en": en, "hi": hi}
G = {  # generic labels
 "place": L("Place", "स्थान"), "date": L("Date", "तारीख"), "time": L("Time", "समय"), "year": L("Year", "वर्ष"), "go": L("Show", "दिखाएँ"), "none": L("None", "कोई नहीं"),
 "sunrise": L("Sunrise", "सूर्योदय"), "sunset": L("Sunset", "सूर्यास्त"), "start": L("Start", "आरंभ"), "end": L("End", "समाप्त"), "until": L("until", "तक"),
 "name": L("Name", "नाम"), "visible": L("Visible here", "यहाँ दिखेगा"), "notVisible": L("Not visible here", "यहाँ नहीं दिखेगा"), "peak": L("Greatest eclipse", "ग्रहण का मध्य"),
 "solar": L("Solar eclipse", "सूर्य ग्रहण"), "lunar": L("Lunar eclipse", "चंद्र ग्रहण"), "ok": L("Yes", "हाँ"), "no": L("No", "नहीं"), "score": L("Score", "अंक"), "total": L("Total", "कुल"),
 "boy": L("Groom", "वर"), "girl": L("Bride", "कन्या"), "moonSign": L("Moon sign", "चंद्र राशि"), "star": L("Birth star", "जन्म नक्षत्र"), "lagna": L("Lagna", "लग्न"),
 "planet": L("Planet", "ग्रह"), "sign": L("Sign", "राशि"), "degree": L("Degree", "अंश"), "house": L("House", "भाव"), "dignity": L("Dignity", "गरिमा"), "retro": L("Retrograde", "वक्री"),
 "dasha": L("Vimshottari dasha", "विंशोत्तरी दशा"), "running": L("Running now", "अभी चल रहा"), "yogas": L("Yogas present", "बने हुए योग"), "moreOnYoga": L("Many of these are common. See what each means.", "इनमें से कई सामान्य हैं। हर एक का अर्थ देखें।"),
 "timeNote": L("The time is read as clock time at the place, including daylight saving as it was then.", "समय उस स्थान की घड़ी का समय माना जाता है, उस समय की डे-लाइट सेविंग सहित।"),
 "gap": L("That clock time did not exist at this place (clocks jumped forward). The time before the jump was used.", "यह घड़ी-समय इस स्थान पर था ही नहीं (घड़ियाँ आगे कूदी थीं)। कूद से पहले का समय लिया गया।"),
 "ambiguous": L("That clock time happened twice (clocks went back). The first one was used.", "यह घड़ी-समय दो बार आया (घड़ियाँ पीछे गई थीं)। पहला लिया गया।"),
 "private": L("Everything is computed on your device. Nothing you enter is sent anywhere.", "सब कुछ आपके उपकरण पर गणित होता है। आप जो भरते हैं वह कहीं नहीं भेजा जाता।"),
 "ayanamsa": L("Ayanamsa", "अयनांश"), "node": L("Rahu", "राहु"), "meanNode": L("Mean", "मध्य"), "trueNode": L("True", "सत्य"), "houses": L("House system", "भाव पद्धति"),
 "notice": L("This page is in English until a native speaker has reviewed a translation.", ""), "back": L("Back to all tools", "सभी उपकरण"),
 "weekday": L("Weekday", "वार"), "tithi": L("Tithi", "तिथि"), "nakshatra": L("Nakshatra", "नक्षत्र"), "yoga": L("Yoga", "योग"), "karana": L("Karana", "करण"), "month": L("Lunar month", "चांद्र मास"),
 "rahu": L("Rahu Kaal", "राहु काल"), "yama": L("Yamagandam", "यमगंड"), "gulika": L("Gulika", "गुलिक"), "abhijit": L("Abhijit", "अभिजित"), "brahma": L("Brahma Muhurta", "ब्रह्म मुहूर्त"),
 "day": L("Day", "दिन"), "night": L("Night", "रात"), "auspicious": L("Auspicious", "शुभ"), "neutral": L("Neutral", "सम"), "inauspicious": L("Inauspicious", "अशुभ"),
}
T = {
 "lookup": {"title": L("Look up a term", "शब्द खोजें"), "intro": L("Type a word in any of the four languages, in any spelling you know.", "चारों भाषाओं में से किसी में, जैसी भी वर्तनी जानते हों, शब्द लिखें।"), "ph": L("for example: sade sati, मांगलिक, চৌঘড়িয়া", "जैसे: sade sati, मांगलिक"), "none": L("No match. Try another spelling.", "कोई मेल नहीं। दूसरी वर्तनी आज़माएँ।")},
 "panchang": {"title": L("Today's Panchang", "आज का पंचांग"), "intro": L("The five limbs, sunrise and sunset, and the windows of the day for your city.", "आपके शहर के लिए पाँच अंग, सूर्योदय-सूर्यास्त और दिन के समय-खंड।")},
 "dates": {"title": L("Festival and vrat dates", "पर्व और व्रत की तिथियाँ"), "intro": L("Festivals, Ekadashi, Pradosh, Purnima, Amavasya and Sankrantis for a year, by city. The date depends on your city's sunrise and moonrise.", "वर्ष भर के पर्व, एकादशी, प्रदोष, पूर्णिमा, अमावस्या और संक्रांतियाँ, शहर के अनुसार। तिथि आपके शहर के सूर्योदय और चंद्रोदय पर निर्भर है।")},
 "birth": {"title": L("Birth star, Moon sign and dasha", "जन्म नक्षत्र, चंद्र राशि और दशा"), "intro": L("Enter a birth date, time and place. This shows the Moon's star and sign and the Vimshottari periods.", "जन्म तिथि, समय और स्थान भरें। यह चंद्र का नक्षत्र, राशि और विंशोत्तरी दशाएँ दिखाता है।")},
 "pitru": {"title": L("Pitru Paksha dates", "पितृ पक्ष की तिथियाँ"), "intro": L("The sixteen days of shraddha for a year, with the day chosen by the afternoon rule.", "एक वर्ष के श्राद्ध के सोलह दिन, अपराह्न नियम से चुने गए।")},
 "sade": {"title": L("Sade Sati check", "साढ़ेसाती जाँच"), "intro": L("Choose your Moon sign to see when Saturn is in the 12th, 1st and 2nd sign from it, and the 4th and 8th.", "अपनी चंद्र राशि चुनें और देखें कि शनि कब उससे 12वीं, 1ली, 2री, तथा 4थी और 8वीं राशि में रहता है।"), "from": L("From year", "आरंभ वर्ष"), "to": L("To year", "अंत वर्ष")},
 "rahukaal": {"title": L("Rahu Kaal for the week", "सप्ताह का राहु काल"), "intro": L("The eighth of the daytime named Rahu Kaal, for seven days, in your city's time.", "दिन का राहु काल नामक आठवाँ भाग, सात दिनों के लिए, आपके शहर के समय में।")},
 "eclipse": {"title": L("Eclipse visibility", "ग्रहण की दृश्यता"), "intro": L("Solar and lunar eclipses for a range of years, and whether each can be seen from your city.", "वर्षों की अवधि के सूर्य और चंद्र ग्रहण, और क्या वे आपके शहर से दिखेंगे।")},
 "tithi": {"title": L("Tithi anniversary finder", "तिथि वार्षिकी खोजक"), "intro": L("Give a birth or death date and time, and the year you want. This finds the civil date on which the same tithi of the same lunar month falls.", "जन्म या मृत्यु की तारीख और समय तथा चाहा गया वर्ष दें। यह उस वर्ष की वह तारीख बताता है जिस पर उसी चांद्र मास की वही तिथि पड़ती है।"), "rule": L("Rule for choosing the day", "दिन चुनने का नियम"), "aparahna": L("Afternoon (shraddha)", "अपराह्न (श्राद्ध)"), "sunrise": L("At sunrise (birthday)", "सूर्योदय पर (जन्मदिन)"), "target": L("Year to find", "खोजने का वर्ष"),
          "none": L("The tithi does not fall in that year with this rule. Try the other rule.", "इस नियम से उस वर्ष यह तिथि नहीं पड़ती। दूसरा नियम आज़माएँ।")},
 "kundali": {"title": L("Birth chart (D1 and D9)", "जन्म कुंडली (D1 और D9)"), "intro": L("A first look at a chart: planets in signs and houses, the Navamsa, the dasha running now, and the yogas present.", "कुंडली की पहली झलक: राशियों और भावों में ग्रह, नवांश, चल रही दशा और बने हुए योग।")},
 "matching": {"title": L("Ashtakoot matching", "अष्टकूट मिलान"), "intro": L("Matching from the two Moon positions, with each of the eight scores explained. A tradition's checklist, one input among many, not a verdict.", "दो चंद्र स्थितियों से मिलान, आठों अंकों की व्याख्या सहित। यह परंपरा की सूची है, अनेक आधारों में एक, निर्णय नहीं।")},
 "muhurta": {"title": L("Muhurta day view", "मुहूर्त दिन-दृश्य"), "intro": L("Choghadiya and the planetary hours for a day, with Tarabala and Chandrabala if you give a birth Moon.", "एक दिन के चौघड़िया और होरा, तथा जन्म चंद्र देने पर ताराबल और चंद्रबल।")},
 "widget": {"title": L("Panchang widget for your site", "आपकी साइट के लिए पंचांग विजेट"), "intro": L("One script tag shows today's Panchang for a city, with a link back. No iframe, no tracking.", "एक स्क्रिप्ट टैग किसी शहर का आज का पंचांग दिखाता है, वापसी लिंक सहित। कोई iframe नहीं, कोई ट्रैकिंग नहीं।")},
}
out = {"version": 1, "review": {"en": "pending", "hi": "pending", "bn": "native-pending", "or": "native-pending"}, "note": "bn and or fall back to English with a notice.", "generic": G, "tools": T}
json.dump(out, open(os.path.join(os.path.dirname(__file__), "..", "tools.json"), "w"), ensure_ascii=False, indent=1)
print(len(G), "generic strings,", len(T), "tools")
