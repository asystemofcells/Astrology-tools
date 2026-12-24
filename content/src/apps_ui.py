#!/usr/bin/env python3
"""Interface strings for the apps (Panchang desktop, Workbench, Android). Authored here, written to content/apps.json.
English and Hindi are drafted and marked review: pending. Bengali and Odia are not drafted: the apps show English with a notice
(marked native-pending) until a native speaker supplies them. Run: python3 content/src/apps_ui.py"""
import json, os
S = {}
def s(k, en, hi): S[k] = {"en": en, "hi": hi}
# shared
s("lagna", "Lagna (rising sign)", "लग्न")
s("today", "Today", "आज"); s("dates", "Dates", "तिथियाँ"); s("month", "Month", "माह"); s("people", "Anniversaries", "वार्षिकी")
s("guide", "Guide", "मार्गदर्शिका"); s("birth_star", "Birth star", "जन्म नक्षत्र"); s("ask", "Ask what this means", "इसका अर्थ पूछें")
s("talk", "Talk to Shashwata", "शाश्वता से बात करें"); s("settings", "Settings", "सेटिंग"); s("language", "Language", "भाषा"); s("city", "City", "शहर")
s("dark", "Dark", "गहरा"); s("next_three", "Next three observances", "अगले तीन अवसर"); s("day_line", "The day", "आज का दिन")
s("ends", "ends", "समाप्त"); s("notice_fallback", "Not yet available in this language: shown in English.", "इस भाषा में अभी उपलब्ध नहीं: अंग्रेज़ी में दिखाया गया।")
s("no_network", "Works without internet. Nothing leaves this device.", "बिना इंटरनेट के चलता है। कुछ भी इस उपकरण से बाहर नहीं जाता।")
s("add", "Add", "जोड़ें"); s("save", "Save", "सहेजें"); s("delete", "Delete", "हटाएँ"); s("name", "Name", "नाम"); s("date", "Date", "तारीख"); s("time", "Time", "समय")
s("birthday", "Birthday (by tithi)", "जन्मदिन (तिथि से)"); s("death_anniv", "Death anniversary (shraddha)", "पुण्यतिथि (श्राद्ध)")
s("remind", "Remind me", "मुझे याद दिलाएँ"); s("reminder_eve", "Tomorrow", "कल"); s("reminder_day", "Today", "आज")
s("checklist", "Checklist", "सूची"); s("search", "Search", "खोजें"); s("no_results", "Nothing found.", "कुछ नहीं मिला।")
s("launch_login", "Start when I sign in", "लॉगिन पर शुरू करें"); s("quit", "Quit", "बंद करें"); s("open", "Open", "खोलें")
s("close", "Close", "बंद करें"); s("avoid", "avoid", "वर्जित"); s("favourable", "favourable", "शुभ"); s("rahu", "Rahu Kaal", "राहु काल"); s("abhijit", "Abhijit", "अभिजित"); s("vrata", "Monthly vratas", "मासिक व्रत"); s("check_input", "Please check the date, time and name.", "कृपया तारीख, समय और नाम जाँचें।"); s("go", "Show", "दिखाएँ"); s("back", "Back", "वापस"); s("planets_tab", "Chart", "कुण्डली"); s("panels", "Panels", "तालिकाएँ"); s("unlock", "Unlock", "खोलें"); s("create_vault", "Choose a passphrase to protect your charts.", "अपनी कुण्डलियों की सुरक्षा के लिए पासफ़्रेज़ चुनें।")
s("pass_note", "The passphrase is not stored anywhere. If it is forgotten, the charts cannot be recovered. Keep a copy of the export file.", "पासफ़्रेज़ कहीं सहेजा नहीं जाता। भूलने पर कुण्डलियाँ वापस नहीं मिल सकतीं। निर्यात फ़ाइल की प्रति रखें।")
s("pass_short", "Use at least 8 characters.", "कम से कम 8 अक्षर रखें।"); s("need_two", "Add two charts to compare.", "तुलना के लिए दो कुण्डलियाँ जोड़ें।")
s("tarabala", "Tara bala", "तारा बल"); s("chandrabala", "Chandra bala", "चंद्र बल"); s("choghadiya", "Choghadiya", "चौघड़िया"); s("hora", "Hora", "होरा")
s("pdf_note", "The PDF is made of page pictures so that Hindi, Bengali and Odia letters join correctly. Its text cannot be selected.", "PDF पृष्ठ-चित्रों से बनता है ताकि हिन्दी, बंगाली और ओड़िया अक्षर सही जुड़ें। इसका पाठ चुना नहीं जा सकता।")
s("h_from_moon", "From Moon", "चन्द्र से"); s("h_name", "Name", "नाम"); s("h_score", "Score", "अंक"); s("h_max", "Out of", "में से"); s("h_ok", "Result", "परिणाम"); s("h_house", "House", "भाव")
for k, en, hi in [("vimshopaka","Vimshopaka bala","विंशोपक बल"),("sadesati","Sade Sati","साढ़े साती")]: s("panel_" + k, en, hi)
s("explain", "Explain", "समझाएँ"); s("method", "Method", "विधि")
# shared by the phone app and the desktop apps
s("review_pending", "Draft text: {brand} has not reviewed it yet.", "मसौदा पाठ: {brand} ने अभी इसकी समीक्षा नहीं की है।")
s("rules_pending", "The rules behind this table have not yet been checked against a printed source.", "इस तालिका के नियम अभी मुद्रित स्रोत से जाँचे नहीं गए हैं।")
s("people_tab", "People", "लोग"); s("light", "Light", "हल्का"); s("system", "Same as device", "उपकरण जैसा"); s("appearance", "Appearance", "रूप")
s("yes", "Yes", "हाँ"); s("no", "No", "नहीं"); s("cancel", "Cancel", "रद्द करें"); s("change", "Change", "बदलें"); s("tomorrow", "Tomorrow", "कल"); s("more", "More", "और")
s("day", "Day", "दिन"); s("month_n", "Month", "माह"); s("year", "Year", "वर्ष"); s("hour", "Hour (0 to 23)", "घंटा (0 से 23)"); s("minute", "Minute", "मिनट")
s("prev_day", "Previous day", "पिछला दिन"); s("next_day", "Next day", "अगला दिन"); s("prev_month", "Previous month", "पिछला माह"); s("next_month", "Next month", "अगला माह")
s("prev_year", "Previous year", "पिछला वर्ष"); s("next_year", "Next year", "अगला वर्ष"); s("back_today", "Back to today", "आज पर लौटें"); s("earlier", "Show earlier dates of this year", "इस वर्ष की बीती तिथियाँ दिखाएँ")
s("list", "List", "सूची"); s("calendar", "Calendar", "कैलेंडर"); s("festivals", "Festivals", "पर्व"); s("eclipses", "Eclipses", "ग्रहण"); s("all", "All", "सभी"); s("calculating", "Calculating", "गणना हो रही है")
s("city_search", "Type a city", "शहर लिखें"); s("city_near", "If your town is not listed, choose the nearest one.", "आपका नगर सूची में न हो तो सबसे नज़दीकी शहर चुनें।")
s("welcome_p", "Tithi, nakshatra and observances for the place you choose. You can change these later in Settings.", "आपके चुने स्थान के लिए तिथि, नक्षत्र और अवसर। इन्हें बाद में सेटिंग में बदला जा सकता है।")
s("begin", "Begin", "शुरू करें"); s("remind_obs", "Remind me on the morning of festivals and vratas", "पर्व और व्रत की सुबह याद दिलाएँ"); s("remind_hour", "Reminder time", "याद दिलाने का समय")
s("remind_blocked", "Notifications are off for this app, so reminders cannot appear.", "इस ऐप की सूचनाएँ बंद हैं, इसलिए याद नहीं दिलाया जा सकता।"); s("remind_open", "Open notification settings", "सूचना सेटिंग खोलें"); s("channel", "Reminders", "अनुस्मारक")
s("people_p", "Save a birthday or a death anniversary once. The date it falls on is worked out by tithi each year.", "जन्मदिन या पुण्यतिथि एक बार सहेजें। हर वर्ष उसकी तारीख तिथि से निकाली जाती है।")
s("add_person", "Add a person", "व्यक्ति जोड़ें"); s("delete_q", "Delete {n}?", "{n} को हटाएँ?"); s("remind_person", "Remind me the day before and on the day", "एक दिन पहले और उसी दिन याद दिलाएँ")
s("time_unknown", "If the time is not known, leave 06:00. Near a change of tithi the date may then differ by a day.", "समय ज्ञात न हो तो 06:00 रहने दें। तिथि बदलने के समय के आसपास तारीख एक दिन अलग हो सकती है।")
s("ask_p", "Finds what the guide already says. It does not write answers.", "मार्गदर्शिका में जो लिखा है वही खोजता है। उत्तर नहीं लिखता।"); s("terms", "Terms", "शब्द")
s("talk_p", "Opens WhatsApp with a message ready. Nothing is sent until you press send there.", "WhatsApp में संदेश तैयार खुलता है। जब तक आप वहाँ भेजें नहीं दबाते, कुछ नहीं जाता।"); s("no_whatsapp", "Nothing on this device could open WhatsApp.", "इस उपकरण पर WhatsApp नहीं खुल सका।")
s("month_key", "The small number is the tithi at sunrise. A dot marks an observance.", "छोटा अंक सूर्योदय की तिथि है। बिंदु किसी अवसर को दिखाता है।")
s("about_disc", "Astrology is a traditional system of interpretation. It is not a science, and it cannot replace medical, legal or financial advice.", "ज्योतिष व्याख्या की एक पारंपरिक पद्धति है। यह विज्ञान नहीं है, और यह चिकित्सा, कानूनी या वित्तीय सलाह का स्थान नहीं ले सकती।")
s("about", "About", "परिचय"); s("version", "Version", "संस्करण"); s("sources", "Open source and data", "मुक्त स्रोत और आँकड़े")
s("accuracy", "Calculated on this device with the Lahiri ayanamsa. Festival days follow the usual tithi rules; practice varies by family and region.", "लाहिरी अयनांश से इसी उपकरण पर गणना। पर्व के दिन सामान्य तिथि नियमों से हैं; परंपरा परिवार और क्षेत्र के अनुसार बदलती है।")
s("moon_phase", "Moon", "चंद्रमा"); s("dasha_now", "running now", "अभी चल रही"); s("fallback_long", "Most text is not yet written in this language and appears in English.", "अधिकांश पाठ अभी इस भाषा में नहीं है और अंग्रेज़ी में दिखता है।")
s("pass_again", "Passphrase again", "पासफ़्रेज़ दोबारा"); s("pass_differ", "The two passphrases are not the same.", "दोनों पासफ़्रेज़ एक जैसे नहीं हैं।"); s("exact_place", "Enter coordinates instead", "निर्देशांक भरें")
s("saved_as", "Saved: {n}", "सहेजा गया: {n}"); s("place_check", "Check the place: latitude -66 to 66, longitude -180 to 180, and a time zone such as Asia/Kolkata.", "स्थान जाँचें: अक्षांश -66 से 66, देशान्तर -180 से 180, और समय क्षेत्र जैसे Asia/Kolkata।")
s("preview_build", "This is a preview. Everything works and no licence is needed.", "यह पूर्वावलोकन है। सब कुछ चलता है और लाइसेंस नहीं चाहिए।")
s("today_is", "Today: {n}", "आज: {n}"); s("this_day", "On this day: {n}", "इस दिन: {n}"); s("lk_chart", "Lal Kitab chart", "लाल किताब कुण्डली"); s("more_times", "More times of this day", "इस दिन के और समय"); s("less_times", "Fewer times", "कम समय दिखाएँ"); s("yamaganda", "Yamaganda", "यमगंड"); s("gulika", "Gulika", "गुलिक"); s("brahma", "Brahma Muhurta", "ब्रह्म मुहूर्त"); s("moonrise", "Moonrise", "चंद्रोदय")
s("ecl_penumbral", "Penumbral", "उपच्छाया"); s("ecl_partial", "Partial", "खंडग्रास"); s("ecl_total", "Total", "खग्रास"); s("ecl_annular", "Annular", "कंकणाकृति")
# licence
s("licence", "Licence", "लाइसेंस"); s("licence_enter", "Enter licence file", "लाइसेंस फ़ाइल दर्ज करें")
s("trial_days", "Trial: {n} days left", "परीक्षण: {n} दिन शेष"); s("trial_over", "The 14-day trial has ended. Enter a licence to continue.", "14 दिन का परीक्षण समाप्त हुआ। जारी रखने के लिए लाइसेंस दर्ज करें।")
s("licensed_to", "Licensed to {n}", "{n} के नाम"); s("licence_bad", "This licence file was not accepted: {why}", "यह लाइसेंस फ़ाइल स्वीकार नहीं हुई: {why}")
# workbench
s("charts", "Charts", "कुण्डलियाँ"); s("new_chart", "New chart", "नई कुण्डली"); s("import", "Import", "आयात"); s("export", "Export", "निर्यात")
s("passphrase", "Passphrase", "पासफ़्रेज़"); s("unlock", "Unlock", "खोलें"); s("wrong_pass", "Wrong passphrase, or the file is damaged.", "पासफ़्रेज़ ग़लत है, या फ़ाइल क्षतिग्रस्त है।")
s("place_lat", "Latitude", "अक्षांश"); s("place_lon", "Longitude", "देशान्तर"); s("tz", "Time zone", "समय क्षेत्र")
s("style", "Chart style", "कुण्डली शैली"); s("north", "North", "उत्तर"); s("south", "South", "दक्षिण"); s("east", "East", "पूर्व")
s("ayanamsa", "Ayanamsa", "अयनांश"); s("node", "Node", "राहु-केतु"); s("true_node", "True node", "सत्य"); s("mean_node", "Mean node", "मध्यम")
s("house_system", "House system", "भाव पद्धति"); s("varga", "Divisional chart", "वर्ग कुण्डली"); s("transit", "Transit", "गोचर"); s("matching", "Matching", "मिलान")
s("muhurta", "Muhurta", "मुहूर्त"); s("lal_kitab", "Lal Kitab", "लाल किताब"); s("report", "Report", "रिपोर्ट"); s("make_pdf", "Make PDF report", "PDF रिपोर्ट बनाएँ")
s("choose_sections", "Choose what to include", "क्या शामिल करना है चुनें"); s("report_about", "About this report", "इस रिपोर्ट के बारे में")
s("report_note", "This report describes positions and periods as calculated from the birth details given. It is a reading aid, not a promise about events.", "यह रिपोर्ट दिए गए जन्म विवरण से गणना की गई स्थितियों और दशाओं का वर्णन करती है। यह समझने का साधन है, घटनाओं का वचन नहीं।")
s("first_chart", "Add your first chart: name, date, time and place.", "अपनी पहली कुण्डली जोड़ें: नाम, तारीख, समय और स्थान।")
s("dasha_tree", "Dasha tree", "दशा वृक्ष"); s("date_slider", "Date", "तारीख"); s("partner_a", "Person A", "व्यक्ति क"); s("partner_b", "Person B", "व्यक्ति ख")
for k, en, hi in [("planets","Planets","ग्रह"),("varga9","Navamsa (D9)","नवांश (D9)"),("dasha","Running dashas","चल रही दशाएँ"),("ashtakavarga","Ashtakavarga","अष्टकवर्ग"),
    ("shadbala","Shadbala","षड्बल"),("bhavabala","Bhava bala","भाव बल"),("yogas","Yogas present","उपस्थित योग"),("kp","KP lords","केपी स्वामी"),("lalkitab","Lal Kitab houses","लाल किताब भाव"),("mangal","Mangal dosha","मंगल दोष")]:
    s("panel_" + k, en, hi)
for k, en, hi in [("graha","Graha","ग्रह"),("sign","Sign","राशि"),("degree","Degree","अंश"),("nakshatra","Nakshatra","नक्षत्र"),("pada","Pada","पद"),("house","House","भाव"),
    ("dignity","Dignity","बल स्थिति"),("motion","Motion","गति"),("level","Level","स्तर"),("lord","Lord","स्वामी"),("start","From","से"),("end","To","तक"),("total","Total","योग"),
    ("star","Star lord","नक्षत्र स्वामी"),("sub","Sub lord","उप स्वामी"),("subsub","Sub-sub","उप-उप"),("signifies","Signifies","कारक"),("grahas","Grahas","ग्रह"),
    ("yoga","Yoga","योग"),("category","Kind","प्रकार"),("points","Points","अंक"),("rupas","Rupas","रूप"),("from","From","से"),("to","To","तक"),("present","Present","है"),("sthana","Sthana","स्थान"),("dig","Dig","दिक्"),("kala","Kala","काल"),("cheshta","Cheshta","चेष्टा"),("naisargika","Naisargika","नैसर्गिक"),("drik","Drik","दृक्"),("adhipati","Adhipati","अधिपति"),("drishti","Drishti","दृष्टि")]:
    s("h_" + k, en, hi)
for k, en, hi in [("rising","Rising (12th from the Moon)","आरंभ (चंद्र से 12वाँ)"),("peak","Peak (over the Moon)","शिखर (चंद्र पर)"),("setting","Setting (2nd from the Moon)","अंत (चंद्र से दूसरा)"),("fourth","Dhaiya (4th from the Moon)","ढैया (चंद्र से चौथा)"),("eighth","Dhaiya (8th from the Moon)","ढैया (चंद्र से आठवाँ)")]:
    s("phase_" + k, en, hi)
for k, en, hi in [("mahapurusha","Pancha Mahapurusha","पंच महापुरुष"),("lunar","From the Moon","चंद्र से"),("solar","From the Sun","सूर्य से"),("raja","Raja","राज"),("dhana","Dhana","धन"),("viparita","Viparita","विपरीत"),("nabhasa","Nabhasa","नाभस"),
    ("exchange","Exchange","परिवर्तन"),("kartari","Kartari","कर्तरी"),("nodal","Rahu and Ketu","राहु-केतु"),("eclipse","Sun or Moon with a node","सूर्य या चंद्र के साथ राहु-केतु"),("conjunction","Conjunction","युति"),("lord","House lords","भावेश"),("house","Houses","भाव"),("dignity","Dignity","ग्रह-गरिमा"),("learning","Learning","विद्या"),("marriage","Marriage","विवाह")]:
    s("yogakind_" + k, en, hi)
s("chart_d1", "Birth chart (D1)", "जन्म कुण्डली (D1)"); s("h_phase", "Phase", "चरण"); s("h_from_lagna", "House from lagna", "लग्न से भाव"); s("sum", "Sarva", "सर्व")
for en, hi in [("Kamada","कामदा"),("Mohini","मोहिनी"),("Nirjala","निर्जला"),("Devshayani","देवशयनी"),("Putrada","पुत्रदा"),("Parsva","पार्श्व (परिवर्तिनी)"),("Papankusha","पापांकुशा"),("Prabodhini (Dev Uthani)","देवउठनी (प्रबोधिनी)"),("Mokshada","मोक्षदा"),("Pausha Putrada","पौष पुत्रदा"),("Jaya","जया"),("Amalaki","आमलकी"),
    ("Papmochani","पापमोचनी"),("Varuthini","वरूथिनी"),("Apara","अपरा"),("Yogini","योगिनी"),("Kamika","कामिका"),("Aja","अजा"),("Indira","इंदिरा"),("Rama","रमा"),("Utpanna","उत्पन्ना"),("Saphala","सफला"),("Shattila","षटतिला"),("Vijaya","विजया"),("Padmini","पद्मिनी"),("Parama","परमा")]:
    s("eka_" + en.lower().replace(" ", "_"), en, hi)
ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
json.dump({"version": 1, "review": {"en": "pending", "hi": "pending", "bn": "native-pending (not drafted, shown in English)", "or": "native-pending (not drafted, shown in English)"}, "strings": S},
          open(os.path.join(ROOT, "content", "apps.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(len(S), "strings")
