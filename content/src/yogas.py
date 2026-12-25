#!/usr/bin/env python3
"""Source of content/yogas.json. Edit here, then run: python3 content/src/yogas.py && python3 tools/port/embed_json.py

Every entry: id, category, rule (see engine/.../Yogas.kt for the rule kinds), what it is in plain words (en, hi), what the
tradition says (en, hi), and a source citation. Citations name the text and chapter as understood by the drafter; every one is
marked verified:false until a person checks the chapter and verse (docs/methods/jhora-checklist.md). review: pending means no
interpretive text is final until Shashwata R. Baliga approves it. Hindi text is drafted for her review.
No entry predicts death, illness or disaster."""
import json, os

BPHS = "Brihat Parashara Hora Shastra"
LATER = "Later usage"   # for names that are not in the classical texts; the entry itself says so
def src(ch, note="", text=BPHS): return {"text": text, "chapter": ch, "verified": False, "note": note}
def r(kind, **kw): d = {"kind": kind}; d.update(kw); return d
def allof(*x): return {"kind": "all", "of": list(x)}
def anyof(*x): return {"kind": "any", "of": list(x)}
KENDRA = [1, 4, 7, 10]; TRIKONA = [1, 5, 9]; DUSTHANA = [6, 8, 12]
def mp(g, en, hi): 
    return (g, r("all", of=[r("inHouse", graha=g, houses=KENDRA), r("dignity", graha=g, any=["Exalted", "Own", "Moolatrikona"])]))

Y = []
def add(id, cat, rule, en, hi, tr_en, tr_hi, ch, name_hi, name_en=None, note="", source=BPHS):
    Y.append({"id": id, "category": cat, "name": {"en": name_en or id.replace("_", " ").title(), "hi": name_hi}, "rule": rule,
              "plain": {"en": en, "hi": hi}, "tradition": {"en": tr_en, "hi": tr_hi}, "source": src(ch, note, source),
              "commonness": {"en": "How often this occurs in an ordinary set of charts will be measured and published (workbench stage 4).", "hi": "साधारण कुंडलियों में यह कितनी बार बनता है, इसकी गणना बाद के चरण में प्रकाशित की जाएगी।"},
              "review": {"en": "pending", "hi": "pending", "bn": "native-pending", "or": "native-pending"}})

# --- Pancha Mahapurusha
PM = [("ruchaka", "Mars", "मंगल", "रुचक", "courage, energy and leadership"), ("bhadra", "Mercury", "बुध", "भद्र", "intellect and skill with words"),
      ("hamsa", "Jupiter", "गुरु", "हंस", "learning, ethics and guidance"), ("malavya", "Venus", "शुक्र", "मालव्य", "comfort, art and relationships"),
      ("sasa", "Saturn", "शनि", "शश", "discipline, endurance and responsibility")]
for id, g, ghi, nhi, qual in PM:
    add(id, "mahapurusha", r("all", of=[r("inHouse", graha=g, houses=KENDRA), r("dignity", graha=g, any=["Exalted", "Own", "Moolatrikona"])]),
        f"{g} is in its own sign or its sign of exaltation, and stands in a kendra (1st, 4th, 7th or 10th house) from the lagna.",
        f"{ghi} अपनी राशि या उच्च राशि में होकर लग्न से केंद्र (1, 4, 7 या 10वें भाव) में स्थित है।",
        f"One of the five 'great person' combinations. The texts link it with {qual}, as one factor among many in a chart.",
        f"पाँच 'महापुरुष' योगों में से एक। ग्रंथ इसे {ghi} के गुणों से जोड़ते हैं; कुंडली में यह अनेक कारकों में से एक है।", "75", nhi)

# --- Moon and Sun based
add("gajakesari", "lunar", r("houseFrom", graha="Jupiter", **{"from": "Moon"}, houses=KENDRA),
    "Jupiter is in the 1st, 4th, 7th or 10th house counted from the Moon.", "गुरु चंद्रमा से केंद्र (1, 4, 7 या 10वें) में है।",
    "A widely quoted combination. The tradition links it with reputation and good judgement; it is very common, since Jupiter falls in a kendra from the Moon in about one chart in three.",
    "बहुचर्चित योग। परंपरा इसे प्रतिष्ठा और विवेक से जोड़ती है; यह बहुत सामान्य है, लगभग हर तीसरी कुंडली में बनता है।", "36", "गजकेसरी")
add("sunapha", "lunar", r("occupants", **{"from": "Moon"}, offset=2, exclude=["Sun", "Rahu", "Ketu"]),
    "A planet other than the Sun, Rahu or Ketu is in the 2nd house from the Moon.", "सूर्य, राहु और केतु को छोड़कर कोई ग्रह चंद्रमा से दूसरे भाव में है।",
    "The texts link it with self-earned means and a resourceful nature.", "ग्रंथ इसे स्वयं अर्जित साधन और स्वावलंबी स्वभाव से जोड़ते हैं।", "36", "सुनफा")
add("anapha", "lunar", r("occupants", **{"from": "Moon"}, offset=12, exclude=["Sun", "Rahu", "Ketu"]),
    "A planet other than the Sun, Rahu or Ketu is in the 12th house from the Moon.", "सूर्य, राहु और केतु को छोड़कर कोई ग्रह चंद्रमा से बारहवें भाव में है।",
    "The texts link it with a well-regarded, comfortable disposition.", "ग्रंथ इसे सम्मानित और सहज स्वभाव से जोड़ते हैं।", "36", "अनफा")
add("durudhara", "lunar", allof(r("occupants", **{"from": "Moon"}, offset=2, exclude=["Sun", "Rahu", "Ketu"]), r("occupants", **{"from": "Moon"}, offset=12, exclude=["Sun", "Rahu", "Ketu"])),
    "Planets (other than the Sun, Rahu and Ketu) are in both the 2nd and the 12th house from the Moon.", "चंद्रमा से दूसरे और बारहवें, दोनों भावों में ग्रह हैं (सूर्य, राहु, केतु को छोड़कर)।",
    "The texts link it with a comfortable life with some generosity.", "ग्रंथ इसे सुखद जीवन और उदारता से जोड़ते हैं।", "36", "दुरुधरा")
add("kemadruma", "lunar", allof(r("not", of=r("occupants", **{"from": "Moon"}, offset=2, exclude=["Sun", "Rahu", "Ketu"])), r("not", of=r("occupants", **{"from": "Moon"}, offset=12, exclude=["Sun", "Rahu", "Ketu"])),
                              r("not", of=r("conjunctAny", graha="Moon", exclude=["Sun", "Rahu", "Ketu"])), r("not", of=r("houseFrom", graha="Moon", **{"from": "Lagna"}, houses=KENDRA))),
    "No planet (other than the Sun, Rahu and Ketu) is in the 2nd or 12th from the Moon or with the Moon, and the Moon is not in a kendra from the lagna.", "चंद्रमा के साथ या उससे दूसरे/बारहवें भाव में कोई ग्रह नहीं है (सूर्य, राहु, केतु को छोड़कर) और चंद्रमा लग्न से केंद्र में नहीं है।",
    "The texts call this an isolated Moon and link it with a feeling of going it alone. Many commentators list conditions that cancel it, and it appears in a large share of charts; it is not a verdict on anyone's life.",
    "ग्रंथ इसे अकेले पड़े चंद्रमा की स्थिति कहते हैं। अनेक टीकाकार इसके निरस्त होने की स्थितियाँ बताते हैं और यह कई कुंडलियों में दिखता है; यह किसी के जीवन पर निर्णय नहीं है।", "36", "केमद्रुम")
add("chandra_mangala", "lunar", r("conjunct", a="Moon", b="Mars"), "The Moon and Mars are in the same sign.", "चंद्रमा और मंगल एक ही राशि में हैं।",
    "The texts link it with enterprise and earning through one's own effort.", "ग्रंथ इसे उद्यम और स्वयं के प्रयास से कमाई से जोड़ते हैं।", "36", "चंद्र-मंगल")
add("adhi", "lunar", r("countIn", grahas=["Mercury", "Venus", "Jupiter"], houses=[6, 7, 8], **{"from": "Moon"}, min=2),
    "At least two of Mercury, Venus and Jupiter are in the 6th, 7th or 8th house from the Moon.", "बुध, शुक्र और गुरु में से कम से कम दो चंद्रमा से 6, 7 या 8वें भाव में हैं।",
    "The texts link it with leadership and a supportive circle.", "ग्रंथ इसे नेतृत्व और सहयोगी वर्ग से जोड़ते हैं।", "36", "अधि")
add("vesi", "solar", r("occupants", **{"from": "Sun"}, offset=2, exclude=["Moon", "Rahu", "Ketu"]), "A planet other than the Moon, Rahu or Ketu is in the 2nd house from the Sun.", "चंद्र, राहु और केतु को छोड़कर कोई ग्रह सूर्य से दूसरे भाव में है।",
    "The texts link it with steadiness and a measured manner.", "ग्रंथ इसे स्थिरता और संयमित व्यवहार से जोड़ते हैं।", "36", "वेशि")
add("vosi", "solar", r("occupants", **{"from": "Sun"}, offset=12, exclude=["Moon", "Rahu", "Ketu"]), "A planet other than the Moon, Rahu or Ketu is in the 12th house from the Sun.", "चंद्र, राहु और केतु को छोड़कर कोई ग्रह सूर्य से बारहवें भाव में है।",
    "The texts link it with skill and a quiet competence.", "ग्रंथ इसे कौशल और शांत योग्यता से जोड़ते हैं।", "36", "वोशि")
add("ubhayachari", "solar", allof(r("occupants", **{"from": "Sun"}, offset=2, exclude=["Moon", "Rahu", "Ketu"]), r("occupants", **{"from": "Sun"}, offset=12, exclude=["Moon", "Rahu", "Ketu"])),
    "Planets (other than the Moon, Rahu and Ketu) are in both the 2nd and the 12th house from the Sun.", "सूर्य से दूसरे और बारहवें दोनों भावों में ग्रह हैं (चंद्र, राहु, केतु को छोड़कर)।",
    "The texts link it with a balanced, dignified bearing.", "ग्रंथ इसे संतुलित और गरिमामय व्यक्तित्व से जोड़ते हैं।", "36", "उभयचारी")
add("budhaditya", "solar", r("conjunct", a="Sun", b="Mercury"), "The Sun and Mercury are in the same sign.", "सूर्य और बुध एक ही राशि में हैं।",
    "The texts link it with analytical ability. It is extremely common, because Mercury never strays far from the Sun, so it is not rare or special.", "ग्रंथ इसे विश्लेषण क्षमता से जोड़ते हैं। यह अत्यंत सामान्य है, क्योंकि बुध सूर्य से अधिक दूर नहीं जाता।", "36", "बुधादित्य")
add("guru_chandala", "conjunction", r("conjunct", a="Jupiter", b="Rahu"), "Jupiter and Rahu are in the same sign.", "गुरु और राहु एक ही राशि में हैं।",
    "A modern label. It is not found in the classical texts under this name. Some astrologers read it as an unconventional approach to learning; this app shows only the arrangement.", "यह एक आधुनिक नाम है; शास्त्रीय ग्रंथों में इस नाम से नहीं मिलता। कुछ ज्योतिषी इसे सीखने के अपरंपरागत तरीके से जोड़ते हैं; यह ऐप केवल स्थिति दिखाता है।", "—", "गुरु चांडाल", note="Not from BPHS; modern usage", source=LATER)
add("shakata", "lunar", r("houseFrom", graha="Moon", **{"from": "Jupiter"}, houses=[6, 8, 12]), "The Moon is in the 6th, 8th or 12th house from Jupiter.", "चंद्रमा गुरु से 6, 8 या 12वें भाव में है।",
    "The texts link it with ups and downs of fortune. Commentators note it is cancelled when the Moon is in a kendra from the lagna.", "ग्रंथ इसे भाग्य के उतार-चढ़ाव से जोड़ते हैं। टीकाकार बताते हैं कि चंद्रमा लग्न से केंद्र में हो तो यह निरस्त होता है।", "36", "शकट", note="The rule does not test the cancellation named in the text")
add("surya_grahana", "eclipse", r("conjunct", a="Sun", b="Rahu"), "The Sun is in the same sign as Rahu.", "सूर्य राहु के साथ एक ही राशि में है।",
    "Called by this name in later works. It shows an arrangement at the birth moment; it says nothing about the sky at any later time. Many astrologers weigh it lightly.", "बाद के ग्रंथों में इस नाम से मिलता है। यह जन्म के क्षण की स्थिति है; इसका बाद के आकाश से कोई संबंध नहीं। अनेक ज्योतिषी इसे हल्का मानते हैं।", "—", "सूर्य ग्रहण", note="Later usage", source=LATER)
add("chandra_grahana", "eclipse", r("conjunct", a="Moon", b="Rahu"), "The Moon is in the same sign as Rahu.", "चंद्रमा राहु के साथ एक ही राशि में है।",
    "Called by this name in later works. It shows an arrangement at the birth moment only. Many astrologers weigh it lightly.", "बाद के ग्रंथों में इस नाम से मिलता है। यह केवल जन्म के क्षण की स्थिति है। अनेक ज्योतिषी इसे हल्का मानते हैं।", "—", "चंद्र ग्रहण", note="Later usage", source=LATER)
add("chandra_grahana_ketu", "eclipse", r("conjunct", a="Moon", b="Ketu"), "The Moon is in the same sign as Ketu.", "चंद्रमा केतु के साथ एक ही राशि में है।",
    "An arrangement at the birth moment; interpretations vary widely between schools.", "जन्म के क्षण की स्थिति; विभिन्न परंपराओं में व्याख्या भिन्न है।", "—", "चंद्र-केतु")
add("angaraka", "conjunction", r("conjunct", a="Mars", b="Rahu"), "Mars and Rahu are in the same sign.", "मंगल और राहु एक ही राशि में हैं।",
    "A later label for this pairing. Schools differ on what it means; this app shows only the arrangement.", "इस युति का बाद का नाम। परंपराओं में इसके अर्थ पर मतभेद हैं; यह ऐप केवल स्थिति दिखाता है।", "—", "अंगारक", note="Later usage", source=LATER)
add("shrapit", "conjunction", r("conjunct", a="Saturn", b="Rahu"), "Saturn and Rahu are in the same sign.", "शनि और राहु एक ही राशि में हैं।",
    "A later label sometimes used to sell remedies. It is not in the classical texts under this name. This app shows only the arrangement.", "बाद का नाम, जिसका उपयोग कभी-कभी उपाय बेचने में होता है। शास्त्रीय ग्रंथों में इस नाम से नहीं मिलता। यह ऐप केवल स्थिति दिखाता है।", "—", "श्रापित", note="Later usage", source=LATER)
add("vish", "conjunction", r("conjunct", a="Moon", b="Saturn"), "The Moon and Saturn are in the same sign.", "चंद्रमा और शनि एक ही राशि में हैं।",
    "A later label. Interpretations vary between schools; this app shows only the arrangement.", "बाद का नाम। परंपराओं में व्याख्या भिन्न है; यह ऐप केवल स्थिति दिखाता है।", "—", "विष", note="Later usage", source=LATER)
add("guru_mangala", "conjunction", r("conjunct", a="Jupiter", b="Mars"), "Jupiter and Mars are in the same sign.", "गुरु और मंगल एक ही राशि में हैं।",
    "The texts link this pairing with energy directed by judgement.", "ग्रंथ इस युति को विवेक से दिशा पाई ऊर्जा से जोड़ते हैं।", "—", "गुरु-मंगल")
add("lakshmi_narayana", "conjunction", r("conjunct", a="Mercury", b="Venus"), "Mercury and Venus are in the same sign.", "बुध और शुक्र एक ही राशि में हैं।",
    "A pairing the tradition links with refinement in speech and taste.", "परंपरा इस युति को वाणी और रुचि की परिष्कृतता से जोड़ती है।", "—", "लक्ष्मीनारायण")
add("kala_sarpa", "nodal", r("kalaSarpa"), "All seven planets (Sun to Saturn) lie on one side of the Rahu-Ketu axis.", "सातों ग्रह (सूर्य से शनि तक) राहु-केतु अक्ष के एक ही ओर हैं।",
    "This label is not in the classical texts; it became popular in the last century. Because Rahu and Ketu are exactly opposite, this fits a visible share of charts, which is why it is so often mentioned. Treat any claim that it needs a paid remedy with caution; this app shows only the arrangement.",
    "यह नाम शास्त्रीय ग्रंथों में नहीं मिलता; पिछली शताब्दी में लोकप्रिय हुआ। राहु-केतु ठीक आमने-सामने होते हैं, इसलिए यह कुंडलियों के एक दिखने योग्य हिस्से में बनता है। किसी भुगतान वाले उपाय की माँग हो तो सावधानी रखें; यह ऐप केवल स्थिति दिखाता है।", "—", "कालसर्प", note="Modern usage; not from BPHS", source=LATER)
# --- house lord yogas
add("raja_kendra_trikona", "raja", r("anyLordPair", a=KENDRA, b=[5, 9]), "The lord of a kendra and the lord of the 5th or 9th house are in the same sign, in each other's sign, or aspect each other.",
    "किसी केंद्र भाव का स्वामी और 5वें या 9वें भाव का स्वामी एक ही राशि में है, राशि-परिवर्तन में है, या परस्पर दृष्टि रखता है।",
    "The classic 'royal' combination. The texts link it with status and opportunity. With four kendras and two trikonas it is common.", "शास्त्रीय 'राजयोग'। ग्रंथ इसे प्रतिष्ठा और अवसर से जोड़ते हैं। चार केंद्र और दो त्रिकोण होने से यह सामान्य है।", "34", "राजयोग")
add("dharma_karmadhipati", "raja", r("lordsRelated", a=9, b=10), "The lords of the 9th and 10th houses are in the same sign, exchange signs, or aspect each other.", "9वें और 10वें भाव के स्वामी एक ही राशि में हैं, राशि-परिवर्तन में हैं, या परस्पर दृष्टि रखते हैं।",
    "The texts link it with purposeful work.", "ग्रंथ इसे उद्देश्यपूर्ण कर्म से जोड़ते हैं।", "34", "धर्मकर्माधिपति")
add("dhana_2_11", "dhana", r("lordsRelated", a=2, b=11), "The lords of the 2nd and 11th houses are in the same sign, exchange signs, or aspect each other.", "2रे और 11वें भाव के स्वामी एक ही राशि में हैं, राशि-परिवर्तन में हैं, या परस्पर दृष्टि रखते हैं।",
    "The texts link it with accumulation of means.", "ग्रंथ इसे साधनों के संचय से जोड़ते हैं।", "41", "धनयोग (2-11)")
add("dhana_5_9", "dhana", r("lordsRelated", a=5, b=9), "The lords of the 5th and 9th houses are in the same sign, exchange signs, or aspect each other.", "5वें और 9वें भाव के स्वामी एक ही राशि में हैं, राशि-परिवर्तन में हैं, या परस्पर दृष्टि रखते हैं।",
    "The texts link it with good fortune from past effort.", "ग्रंथ इसे पूर्व प्रयास से मिले सौभाग्य से जोड़ते हैं।", "41", "धनयोग (5-9)")
add("dhana_2_9", "dhana", r("lordsRelated", a=2, b=9), "The lords of the 2nd and 9th houses are in the same sign, exchange signs, or aspect each other.", "2रे और 9वें भाव के स्वामी एक ही राशि में हैं, राशि-परिवर्तन में हैं, या परस्पर दृष्टि रखते हैं।",
    "The texts link it with means supported by fortune.", "ग्रंथ इसे भाग्य से सहारा पाए साधनों से जोड़ते हैं।", "41", "धनयोग (2-9)")
add("lagna_lord_9", "dhana", r("lordsRelated", a=1, b=9), "The lords of the 1st and 9th houses are in the same sign, exchange signs, or aspect each other.", "1ले और 9वें भाव के स्वामी एक ही राशि में हैं, राशि-परिवर्तन में हैं, या परस्पर दृष्टि रखते हैं।",
    "The texts link it with fortune that supports the person's own efforts.", "ग्रंथ इसे व्यक्ति के प्रयासों को मिलने वाले भाग्य से जोड़ते हैं।", "41", "लग्नेश-भाग्येश")
add("yogakaraka", "raja", r("anyYogakaraka"), "A planet owns both a kendra and a trikona house (counting from the lagna, and not only the lagna itself).", "कोई ग्रह एक केंद्र और एक त्रिकोण भाव, दोनों का स्वामी है।",
    "Such a planet is called a yogakaraka; the texts regard it as a helpful planet for that lagna.", "ऐसे ग्रह को योगकारक कहा जाता है; ग्रंथ इसे उस लग्न के लिए सहायक ग्रह मानते हैं।", "34", "योगकारक")
add("harsha", "viparita", r("lordHouseIn", house=6, houses=DUSTHANA), "The lord of the 6th house is in the 6th, 8th or 12th house.", "छठे भाव का स्वामी 6, 8 या 12वें भाव में है।",
    "A 'reversal' combination: the texts say the difficulty of that house is eased, giving robustness.", "'विपरीत' योग: ग्रंथ कहते हैं कि उस भाव की कठिनाई घटती है और दृढ़ता मिलती है।", "36", "हर्ष")
add("sarala", "viparita", r("lordHouseIn", house=8, houses=DUSTHANA), "The lord of the 8th house is in the 6th, 8th or 12th house.", "आठवें भाव का स्वामी 6, 8 या 12वें भाव में है।",
    "A 'reversal' combination: the texts link it with resilience.", "'विपरीत' योग: ग्रंथ इसे सहनशीलता से जोड़ते हैं।", "36", "सरल")
add("vimala", "viparita", r("lordHouseIn", house=12, houses=DUSTHANA), "The lord of the 12th house is in the 6th, 8th or 12th house.", "बारहवें भाव का स्वामी 6, 8 या 12वें भाव में है।",
    "A 'reversal' combination: the texts link it with an independent mind.", "'विपरीत' योग: ग्रंथ इसे स्वतंत्र विचार से जोड़ते हैं।", "36", "विमल")
add("daridra_11", "lord", r("lordHouseIn", house=11, houses=DUSTHANA), "The lord of the 11th house is in the 6th, 8th or 12th house.", "11वें भाव का स्वामी 6, 8 या 12वें भाव में है।",
    "The texts link it with gains that come with effort.", "ग्रंथ इसे प्रयास से मिलने वाले लाभ से जोड़ते हैं।", "41", "लाभेश दुःस्थान में")
add("maha_parivartana", "exchange", r("anyExchange", excludeDusthana=True), "Two planets are in each other's signs, and neither sign is a 6th, 8th or 12th house.", "दो ग्रह एक-दूसरे की राशि में हैं और कोई भी राशि 6, 8 या 12वाँ भाव नहीं है।",
    "The texts link such an exchange with a strong tie between the two houses.", "ग्रंथ ऐसे राशि-परिवर्तन को दोनों भावों के मज़बूत संबंध से जोड़ते हैं।", "34", "महापरिवर्तन")
add("dainya", "exchange", r("anyExchange", onlyDusthana=True), "Two planets are in each other's signs, and one of the houses is the 6th, 8th or 12th.", "दो ग्रह एक-दूसरे की राशि में हैं और उनमें से एक भाव 6, 8 या 12वाँ है।",
    "The texts link this with mixed results from the houses involved.", "ग्रंथ इसे शामिल भावों के मिले-जुले फल से जोड़ते हैं।", "34", "दैन्य")
add("neecha_bhanga", "dignity", r("anyNeechaBhanga"), "A debilitated planet whose sign lord stands in a kendra from the lagna or from the Moon.", "नीच का ग्रह, जिसकी राशि का स्वामी लग्न या चंद्रमा से केंद्र में है।",
    "The texts say the weakness of the debilitated planet is cancelled.", "ग्रंथ कहते हैं कि नीच ग्रह की दुर्बलता निरस्त हो जाती है।", "—", "नीचभंग", note="Widely given; cancellation rules vary")
add("vargottama", "dignity", r("anyVargottama"), "A planet is in the same sign in the birth chart (D1) and the Navamsa (D9).", "कोई ग्रह जन्म कुंडली (D1) और नवांश (D9) में एक ही राशि में है।",
    "The texts regard such a planet as strengthened.", "ग्रंथ ऐसे ग्रह को बलवान मानते हैं।", "—", "वर्गोत्तम")
add("amala", "house", r("beneficIn", houses=[10], **{"from": "Lagna"}), "A natural benefic (Jupiter, Venus, Mercury or the waxing Moon) is in the 10th house from the lagna.", "कोई शुभ ग्रह (गुरु, शुक्र, बुध या शुक्ल पक्ष का चंद्रमा) लग्न से दसवें भाव में है।",
    "The texts link it with a good name from one's work.", "ग्रंथ इसे कर्म से मिली अच्छी ख्याति से जोड़ते हैं।", "36", "अमला")
add("amala_moon", "house", r("beneficIn", houses=[10], **{"from": "Moon"}), "A natural benefic is in the 10th house from the Moon.", "कोई शुभ ग्रह चंद्रमा से दसवें भाव में है।",
    "The texts link it with a good name from one's work.", "ग्रंथ इसे कर्म से मिली अच्छी ख्याति से जोड़ते हैं।", "36", "अमला (चंद्र से)")
add("shubha_kartari", "kartari", r("kartari", benefic=True), "Natural benefics are in both the 2nd and the 12th house from the lagna.", "लग्न से दूसरे और बारहवें दोनों भावों में शुभ ग्रह हैं।",
    "The texts regard the lagna as protected between supporters.", "ग्रंथ लग्न को सहायकों के बीच सुरक्षित मानते हैं।", "36", "शुभ कर्तरी")
add("papa_kartari", "kartari", r("kartari", benefic=False), "Natural malefics are in both the 2nd and the 12th house from the lagna.", "लग्न से दूसरे और बारहवें दोनों भावों में पाप ग्रह हैं।",
    "The texts regard the lagna as hemmed in, which is read as a need for patience. It is a position, not a prediction.", "ग्रंथ लग्न को घिरा हुआ मानते हैं, जिसे धैर्य की आवश्यकता के रूप में पढ़ा जाता है। यह स्थिति है, भविष्यवाणी नहीं।", "36", "पाप कर्तरी")
add("vasumati", "house", r("countIn", grahas=["Jupiter", "Venus", "Mercury"], houses=[3, 6, 10, 11], **{"from": "Moon"}, min=2), "At least two of Jupiter, Venus and Mercury are in the 3rd, 6th, 10th or 11th house from the Moon.", "गुरु, शुक्र और बुध में से कम से कम दो चंद्रमा से 3, 6, 10 या 11वें भाव में हैं।",
    "The texts link it with growing means.", "ग्रंथ इसे बढ़ते साधनों से जोड़ते हैं।", "36", "वसुमती")
add("chatussagara", "house", r("allOccupied", houses=KENDRA), "All four kendras (1st, 4th, 7th, 10th) are occupied by planets.", "चारों केंद्र (1, 4, 7, 10) में ग्रह हैं।",
    "The texts link it with wide reach and renown.", "ग्रंथ इसे व्यापक पहुँच और ख्याति से जोड़ते हैं।", "35", "चतुःसागर")
add("saraswati", "learning", allof(r("countIn", grahas=["Jupiter", "Venus", "Mercury"], houses=[1, 2, 4, 5, 7, 9, 10], min=3), r("dignity", graha="Jupiter", any=["Exalted", "Own", "Moolatrikona", "GreatFriend", "Friend"])),
    "Jupiter, Venus and Mercury are all in a kendra, trikona or the 2nd house, and Jupiter is in its own, exalted or friendly sign.", "गुरु, शुक्र और बुध तीनों केंद्र, त्रिकोण या दूसरे भाव में हैं और गुरु स्वराशि, उच्च या मित्र राशि में है।",
    "The texts link it with learning and skill in the arts.", "ग्रंथ इसे विद्या और कलाओं में कुशलता से जोड़ते हैं।", "36", "सरस्वती")
add("lakshmi", "dhana", allof(r("lordHouseIn", house=9, houses=KENDRA + [5, 9]), r("lordDignity", house=9, any=["Exalted", "Own", "Moolatrikona"]), r("lordHouseIn", house=1, houses=KENDRA + [5, 9])),
    "The lord of the 9th house is in its own or exalted sign in a kendra or trikona, and the lagna lord is also in a kendra or trikona.", "नवम भाव का स्वामी स्वराशि या उच्च में केंद्र/त्रिकोण में है और लग्नेश भी केंद्र या त्रिकोण में है।",
    "The texts link it with comfort and grace.", "ग्रंथ इसे सुख और शालीनता से जोड़ते हैं।", "36", "लक्ष्मी")
# --- Nabhasa: Sankhya (number of signs occupied) and Asraya (modality)
for n, nm, nhi in [(1, "gola", "गोल"), (2, "yuga", "युग"), (3, "sula", "शूल"), (4, "kedara", "केदार"), (5, "pasa", "पाश"), (6, "dama", "दाम"), (7, "veena", "वीणा")]:
    add(nm, "nabhasa", r("signsOccupied", n=n), f"The seven planets from the Sun to Saturn occupy exactly {n} different sign{'s' if n > 1 else ''}.", f"सूर्य से शनि तक के सात ग्रह ठीक {n} अलग राशि{'यों' if n > 1 else ''} में हैं।",
        "One of the Nabhasa (sky-pattern) yogas, which describe how widely the planets are spread. The texts attach general character descriptions to each pattern.", "नाभस (आकाश-आकृति) योगों में से एक, जो ग्रहों के फैलाव को बताते हैं। ग्रंथ हर आकृति से सामान्य स्वभाव जोड़ते हैं।", "35", nhi)
for nm, mod, nhi, mname in [("rajju", 0, "रज्जु", "movable"), ("musala", 1, "मुसल", "fixed"), ("nala", 2, "नल", "dual")]:
    add(nm, "nabhasa", r("allModality", modality=mod), f"All seven planets from the Sun to Saturn are in {mname} signs.", f"सूर्य से शनि तक सातों ग्रह {'चर' if mod == 0 else 'स्थिर' if mod == 1 else 'द्विस्वभाव'} राशियों में हैं।",
        "One of the Nabhasa yogas of 'dependence' (Asraya) on sign type.", "राशि-प्रकार पर आधारित नाभस 'आश्रय' योगों में से एक।", "35", nhi)
add("mala", "nabhasa", r("beneficsInKendras", count=3, benefic=True), "Three different kendras are each occupied by a natural benefic.", "तीन अलग-अलग केंद्रों में शुभ ग्रह हैं।",
    "A Nabhasa 'garland' yoga.", "नाभस 'माला' योग।", "35", "माला")
add("sarpa_dala", "nabhasa", r("beneficsInKendras", count=3, benefic=False), "Three different kendras are each occupied by a natural malefic.", "तीन अलग-अलग केंद्रों में पाप ग्रह हैं।",
    "A Nabhasa 'serpent' dala yoga, a name for the pattern only.", "नाभस 'सर्प' दल योग, केवल आकृति का नाम।", "35", "सर्प दल")
add("kahala", "lord", allof(r("lordHouseIn", house=4, houses=KENDRA), r("lordHouseIn", house=9, houses=KENDRA), r("lordHouseIn", house=1, houses=KENDRA)), "The lords of the 4th, 9th and 1st houses are all in kendras.", "4थे, 9वें और 1ले भाव के स्वामी तीनों केंद्र में हैं।",
    "The texts link it with initiative and some boldness.", "ग्रंथ इसे पहल और साहस से जोड़ते हैं।", "36", "काहल")
add("parvata", "house", allof(r("beneficInAnyOf", houses=KENDRA), r("noMaleficIn", houses=[6, 8])), "A natural benefic is in a kendra, and no natural malefic is in the 6th or 8th house.", "कोई शुभ ग्रह केंद्र में है और 6ठे या 8वें भाव में कोई पाप ग्रह नहीं है।",
    "The texts link it with steady good standing.", "ग्रंथ इसे स्थिर अच्छी प्रतिष्ठा से जोड़ते हैं।", "36", "पर्वत")
add("budha_guru_kendra", "learning", allof(r("inHouse", graha="Mercury", houses=KENDRA), r("inHouse", graha="Jupiter", houses=KENDRA)), "Mercury and Jupiter are both in kendras.", "बुध और गुरु दोनों केंद्र में हैं।",
    "A combination of the two teaching planets; the texts link it with learning.", "दो विद्या-ग्रहों का योग; ग्रंथ इसे विद्या से जोड़ते हैं।", "—", "बुध-गुरु केंद्र")
add("ruling_exalted", "dignity", r("countDignity", any=["Exalted"], min=2), "Two or more planets are in their signs of exaltation.", "दो या अधिक ग्रह अपनी उच्च राशि में हैं।",
    "The texts regard exalted planets as strengthened.", "ग्रंथ उच्च ग्रहों को बलवान मानते हैं।", "—", "उच्च ग्रह")
add("debilitated_many", "dignity", r("countDignity", any=["Debilitated"], min=2), "Two or more planets are in their signs of debilitation.", "दो या अधिक ग्रह अपनी नीच राशि में हैं।",
    "Reading depends heavily on cancellation rules (see Neecha Bhanga); a position, not a prediction.", "व्याख्या निरस्तीकरण नियमों (नीचभंग) पर निर्भर है; यह स्थिति है, भविष्यवाणी नहीं।", "—", "अनेक नीच ग्रह")
add("moon_waxing_strong", "lunar", r("moonWaxingAndStrong"), "The Moon is waxing (Shukla paksha) and in a kendra or trikona from the lagna.", "चंद्रमा शुक्ल पक्ष में है और लग्न से केंद्र या त्रिकोण में है।",
    "The texts regard a bright Moon in a supportive house as a strengthened Moon.", "ग्रंथ शुक्ल पक्ष के चंद्रमा को सहायक भाव में बलवान मानते हैं।", "—", "बलवान चंद्र")
add("venus_jupiter_conj", "conjunction", r("conjunct", a="Venus", b="Jupiter"), "Venus and Jupiter are in the same sign.", "शुक्र और गुरु एक ही राशि में हैं।",
    "The tradition links the pairing of the two benefics with ease and refinement.", "परंपरा दोनों शुभ ग्रहों की युति को सहजता और परिष्कार से जोड़ती है।", "—", "शुक्र-गुरु")
add("sun_moon_conj", "conjunction", r("conjunct", a="Sun", b="Moon"), "The Sun and Moon are in the same sign (a new moon birth).", "सूर्य और चंद्रमा एक ही राशि में हैं (अमावस्या के निकट जन्म)।",
    "A new-moon birth; the texts treat the Moon as weak by phase, which is why the position is noted.", "अमावस्या के निकट जन्म; ग्रंथ कलाहीन चंद्रमा को कमज़ोर मानते हैं, इसलिए स्थिति दर्ज होती है।", "—", "सूर्य-चंद्र")
add("jupiter_exalted_or_own", "dignity", r("dignity", graha="Jupiter", any=["Exalted", "Own", "Moolatrikona"]), "Jupiter is in its own sign, its moolatrikona or its exaltation sign.", "गुरु स्वराशि, मूलत्रिकोण या उच्च राशि में है।",
    "The tradition regards a dignified Jupiter as helpful.", "परंपरा बलवान गुरु को सहायक मानती है।", "—", "बलवान गुरु")
add("saturn_exalted_or_own", "dignity", r("dignity", graha="Saturn", any=["Exalted", "Own", "Moolatrikona"]), "Saturn is in its own sign, its moolatrikona or its exaltation sign.", "शनि स्वराशि, मूलत्रिकोण या उच्च राशि में है।",
    "The tradition regards a dignified Saturn as steadying.", "परंपरा बलवान शनि को स्थिरता देने वाला मानती है।", "—", "बलवान शनि")
add("mars_exalted_or_own", "dignity", r("dignity", graha="Mars", any=["Exalted", "Own", "Moolatrikona"]), "Mars is in its own sign, its moolatrikona or its exaltation sign.", "मंगल स्वराशि, मूलत्रिकोण या उच्च राशि में है।",
    "The tradition regards a dignified Mars as energetic and disciplined.", "परंपरा बलवान मंगल को ऊर्जावान और अनुशासित मानती है।", "—", "बलवान मंगल")
add("lagna_lord_kendra_trikona", "lord", r("lordHouseIn", house=1, houses=KENDRA + [5, 9]), "The lagna lord is in a kendra or trikona.", "लग्नेश केंद्र या त्रिकोण में है।",
    "The texts regard a well-placed lagna lord as supporting the whole chart.", "ग्रंथ अच्छी तरह स्थित लग्नेश को पूरी कुंडली का सहारा मानते हैं।", "—", "लग्नेश बलवान")
add("lagna_lord_dusthana", "lord", r("lordHouseIn", house=1, houses=DUSTHANA), "The lagna lord is in the 6th, 8th or 12th house.", "लग्नेश 6, 8 या 12वें भाव में है।",
    "The tradition reads this as effort needed before results show. A position, not a prediction.", "परंपरा इसे फल दिखने से पहले प्रयास की आवश्यकता के रूप में पढ़ती है। यह स्थिति है, भविष्यवाणी नहीं।", "—", "लग्नेश दुःस्थान में")
add("tenth_lord_kendra_trikona", "lord", r("lordHouseIn", house=10, houses=KENDRA + [5, 9]), "The lord of the 10th house is in a kendra or trikona.", "दशमेश केंद्र या त्रिकोण में है।",
    "The texts link it with a stable working life.", "ग्रंथ इसे स्थिर कार्यजीवन से जोड़ते हैं।", "—", "दशमेश बलवान")
add("second_lord_own_house", "lord", r("lordHouseIn", house=2, houses=[2]), "The lord of the 2nd house is in the 2nd house.", "द्वितीयेश दूसरे भाव में ही है।",
    "The texts link it with steady means.", "ग्रंथ इसे स्थिर साधनों से जोड़ते हैं।", "—", "द्वितीयेश स्वगृह")
add("fifth_lord_kendra_trikona", "lord", r("lordHouseIn", house=5, houses=KENDRA + [5, 9]), "The lord of the 5th house is in a kendra or trikona.", "पंचमेश केंद्र या त्रिकोण में है।",
    "The texts link it with good judgement and learning.", "ग्रंथ इसे अच्छे विवेक और विद्या से जोड़ते हैं।", "—", "पंचमेश बलवान")
add("seventh_lord_kendra_trikona", "lord", r("lordHouseIn", house=7, houses=KENDRA + [5, 9]), "The lord of the 7th house is in a kendra or trikona.", "सप्तमेश केंद्र या त्रिकोण में है।",
    "The texts link it with a supportive partnership.", "ग्रंथ इसे सहयोगी साझेदारी से जोड़ते हैं।", "—", "सप्तमेश बलवान")
add("ninth_lord_kendra_trikona", "lord", r("lordHouseIn", house=9, houses=KENDRA + [5, 9]), "The lord of the 9th house is in a kendra or trikona.", "भाग्येश केंद्र या त्रिकोण में है।",
    "The texts link it with good fortune.", "ग्रंथ इसे सौभाग्य से जोड़ते हैं।", "—", "भाग्येश बलवान")
add("benefics_trikona", "house", r("countIn", grahas=["Jupiter", "Venus", "Mercury"], houses=[1, 5, 9], min=2), "At least two of Jupiter, Venus and Mercury are in the 1st, 5th or 9th house.", "गुरु, शुक्र और बुध में से कम से कम दो 1, 5 या 9वें भाव में हैं।",
    "The texts link it with supportive influences on the lagna and the trikonas.", "ग्रंथ इसे लग्न और त्रिकोणों पर सहायक प्रभाव से जोड़ते हैं।", "—", "शुभ त्रिकोण")
add("mars_dosha_marker", "marriage", r("houseFrom", graha="Mars", **{"from": "Lagna"}, houses=[1, 2, 4, 7, 8, 12]), "Mars is in the 1st, 2nd, 4th, 7th, 8th or 12th house from the lagna.", "मंगल लग्न से 1, 2, 4, 7, 8 या 12वें भाव में है।",
    "Used in matching (Mangal dosha). It occurs in roughly half of all charts, and the tradition lists many cancellations (see the matching view).", "मिलान में उपयोग (मांगलिक दोष)। यह लगभग आधी कुंडलियों में बनता है और परंपरा में अनेक निरस्तीकरण बताए गए हैं (मिलान दृश्य देखें)।", "—", "मंगल स्थिति")

out = {"version": 1, "note": "review pending: no interpretive text is final until approved; bn and or are native-pending", "count": len(Y), "yogas": Y}
assert len({y["id"] for y in Y}) == len(Y), "duplicate ids"
json.dump(out, open(os.path.join(os.path.dirname(__file__), "..", "yogas.json"), "w"), ensure_ascii=False, indent=1)
print(len(Y), "yogas written")
