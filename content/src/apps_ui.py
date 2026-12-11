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
s("pass_short", "Use at least 4 characters.", "कम से कम 4 अक्षर रखें।"); s("need_two", "Add two charts to compare.", "तुलना के लिए दो कुण्डलियाँ जोड़ें।")
s("tarabala", "Tara bala", "तारा बल"); s("chandrabala", "Chandra bala", "चंद्र बल"); s("choghadiya", "Choghadiya", "चौघड़िया"); s("hora", "Hora", "होरा")
s("varshfal_pending", "The yearly (varshfal) table is not included yet: it needs a printed source to be checked against.", "वार्षिक (वर्षफल) तालिका अभी शामिल नहीं है: इसे जाँचने के लिए मुद्रित स्रोत चाहिए।")
s("pdf_note", "The PDF is made of page pictures so that Hindi, Bengali and Odia letters join correctly. Its text cannot be selected.", "PDF पृष्ठ-चित्रों से बनता है ताकि हिन्दी, बंगाली और ओड़िया अक्षर सही जुड़ें। इसका पाठ चुना नहीं जा सकता।")
s("h_from_moon", "From Moon", "चन्द्र से"); s("h_name", "Name", "नाम"); s("h_score", "Score", "अंक"); s("h_max", "Out of", "में से"); s("h_ok", "Result", "परिणाम"); s("h_house", "House", "भाव")
for k, en, hi in [("vimshopaka","Vimshopaka bala","विंशोपक बल"),("sadesati","Sade Sati","साढ़े साती")]: s("panel_" + k, en, hi)
s("explain", "Explain", "समझाएँ"); s("method", "Method", "विधि")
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
    ("yoga","Yoga","योग"),("category","Kind","प्रकार"),("points","Points","अंक"),("rupas","Rupas","रूप"),("from","From","से"),("present","Present","है")]:
    s("h_" + k, en, hi)
ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
json.dump({"version": 1, "review": {"en": "pending", "hi": "pending", "bn": "native-pending (not drafted, shown in English)", "or": "native-pending (not drafted, shown in English)"}, "strings": S},
          open(os.path.join(ROOT, "content", "apps.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(len(S), "strings")
