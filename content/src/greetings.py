#!/usr/bin/env python3
"""The words of the greeting cards (apps: "Greetings"): content/greetings.json. python3 content/src/greetings.py
A greeting wishes well. It promises nothing, foretells nothing and frightens nobody. Days of mourning (Pitru Paksha, Sarva Pitru Amavasya), Amavasya and
eclipses have none. Hindi and English wait for Shashwata R. Baliga's review; Bengali and Odia for a native reader. The person who sends one can change every word."""
import json, os
D = {}; ORDER = []
def d(id, art, tone, en, hi, bn, or_, te, th, day=False, kind="day"):
    """One occasion: its picture and colours to begin with, the title in four languages, a sentence in English and Hindi. day: a vrata, wished for quietly."""
    D[id] = {"kind": kind, "art": art, "tone": tone,
        "title": {"en": en if day or kind == "own" else "Happy " + en, "hi": hi, "bn": bn, "or": or_},
        "under": {"en": "Good wishes for the day" if day else "", "hi": "" if kind == "own" and hi.endswith("एँ") else "की शुभकामनाएँ", "bn": "", "or": ""}, "text": {"en": te, "hi": th}}
S = "শুভ "; O = "ଶୁଭ "
# ---- the year's days ----
d("makarsankranti", "kite", "cream", "Makar Sankranti", "मकर संक्रांति", S+"মকর সংক্রান্তি", O+"ମକର ସଂକ୍ରାନ୍ତି", "The Sun turns north today. May your home have warmth, til and good company.", "आज से सूर्य उत्तरायण हैं। आपके घर में गुड़ की मिठास और अपनों का साथ बना रहे।")
d("vasantpanchami", "lotus", "saffron", "Vasant Panchami", "वसंत पंचमी", S+"বসন্ত পঞ্চমী", O+"ବସନ୍ତ ପଞ୍ଚମୀ", "May Saraswati bless all that you learn, make and teach.", "माँ सरस्वती आपके सीखने, रचने और सिखाने पर कृपा रखें।")
d("rathasaptami", "sun", "saffron", "Ratha Saptami", "रथ सप्तमी", S+"রথ সপ্তমী", O+"ରଥ ସପ୍ତମୀ", "May the light of the Sun stay with you through the year.", "सूर्यदेव का प्रकाश वर्ष भर आपके साथ रहे।")
d("mahashivratri", "crescent", "night", "Maha Shivaratri", "महाशिवरात्रि", S+"মহাশিবরাত্রি", O+"ମହାଶିବରାତ୍ରି", "Har Har Mahadev. May tonight's prayer bring you a quiet mind.", "हर हर महादेव। आज की आराधना आपके मन को शांति दे।")
d("holika", "colours", "maroon", "Holika Dahan", "होलिका दहन", S+"হোলিকা দহন", O+"ହୋଳିକା ଦହନ", "May old quarrels go into the fire and friends come nearer.", "पुराने मनमुटाव इस अग्नि में जाएँ और अपने पास आएँ।")
d("holi", "colours", "cream", "Holi", "होली", S+"হোলি", O+"ହୋଲି", "May your day be full of colour, laughter and good food.", "आपका दिन रंग, हँसी और मिठास से भरा हो।")
d("rangpanchami", "colours", "cream", "Rang Panchami", "रंग पंचमी", S+"রঙ পঞ্চমী", O+"ରଙ୍ଗ ପଞ୍ଚମୀ", "One more day of colours, with love to all at home.", "रंगों का एक और दिन, घर के सभी को स्नेह।")
d("sheetalaashtami", "kalash", "cream", "Sheetala Ashtami", "शीतला अष्टमी", S+"শীতলা অষ্টমী", O+"ଶୀତଳା ଅଷ୍ଟମୀ", "May Sheetala Mata's blessing be on your home.", "माँ शीतला की कृपा आपके घर पर बनी रहे।", True)
d("ugadi", "toran", "cream", "New Year", "नव संवत्सर", S+"উগাদি", O+"ଉଗାଦି", "A new year begins today. May it begin with a good word and a full home.", "आज नया संवत्सर आरंभ हुआ। यह अच्छी वाणी और भरे-पूरे घर के साथ आरंभ हो।")
d("gangaur", "garland", "cream", "Gangaur", "गणगौर", S+"গণগৌর", O+"ଗଣଗୌର", "May Gauri and Ishar bless your home with affection.", "गौरी और ईसर आपके घर में स्नेह बनाए रखें।")
d("ramnavami", "sun", "saffron", "Ram Navami", "राम नवमी", S+"রাম নবমী", O+"ରାମ ନବମୀ", "May Shri Ram's patience and truth guide us all.", "श्रीराम का धैर्य और सत्य हम सबका मार्ग दिखाए।")
d("hanumanjayanti", "sun", "saffron", "Hanuman Jayanti", "हनुमान जयंती", S+"হনুমান জয়ন্তী", O+"ହନୁମାନ ଜୟନ୍ତୀ", "May Hanuman ji give you strength and a humble heart.", "हनुमान जी आपको बल और विनम्र मन दें।")
d("akshayatritiya", "kalash", "cream", "Akshaya Tritiya", "अक्षय तृतीया", S+"অক্ষয় তৃতীয়া", O+"ଅକ୍ଷୟ ତୃତୀୟା", "May the good that you begin and give today stay with you.", "आज आप जो शुभ आरंभ करें और जो दें, उसका पुण्य बना रहे।")
d("parashurama", "sun", "maroon", "Parashurama Jayanti", "परशुराम जयंती", S+"পরশুরাম জয়ন্তী", O+"ପର୍ଶୁରାମ ଜୟନ୍ତୀ", "May we have the courage to stand for what is right.", "जो उचित है, उसके साथ खड़े रहने का साहस हम सबको मिले।")
d("buddhapurnima", "lotus", "cream", "Buddha Purnima", "बुद्ध पूर्णिमा", S+"বুদ্ধ পূর্ণিমা", O+"ବୁଦ୍ଧ ପୂର୍ଣ୍ଣିମା", "May kindness and a calm mind go with you.", "करुणा और शांत मन आपके साथ रहें।")
d("vatsavitri", "garland", "leaf", "Vat Savitri", "वट सावित्री व्रत", S+"বট সাবিত্রী ব্রত", O+"ବଟ ସାବିତ୍ରୀ ବ୍ରତ", "May your prayer under the banyan be heard, and your home stay full of love.", "वट वृक्ष के नीचे की आपकी प्रार्थना सुनी जाए और घर में प्रेम बना रहे।", True)
d("rathyatra", "wheel", "maroon", "Rath Yatra", "जगन्नाथ रथ यात्रा", S+"রথযাত্রা", O+"ରଥଯାତ୍ରା", "Jai Jagannath. May the chariot bring joy to your street and your home.", "जय जगन्नाथ। प्रभु का रथ आपके घर-आँगन में आनंद लाए।")
d("gurupurnima", "moon", "maroon", "Guru Purnima", "गुरु पूर्णिमा", S+"গুরু পূর্ণিমা", O+"ଗୁରୁ ପୂର୍ଣ୍ଣିମା", "With thanks to everyone who has taught us something true.", "जिन सबने हमें कुछ सच्चा सिखाया, उन्हें प्रणाम और धन्यवाद।")
d("shravansomvar", "crescent", "night", "Shravan Monday", "श्रावण सोमवार", S+"শ্রাবণ সোমবার", O+"ଶ୍ରାବଣ ସୋମବାର", "Har Har Mahadev. May this Shravan be peaceful for you and yours.", "हर हर महादेव। यह श्रावण आपके और आपके परिवार के लिए शांतिमय हो।", True)
d("hariyaliteej", "garland", "leaf", "Hariyali Teej", "हरियाली तीज", S+"হরিয়ালি তীজ", O+"ହରିୟାଳୀ ତୀଜ", "May this green season bring swings, songs and sweetness to your home.", "यह हरियाली आपके घर में झूले, गीत और मिठास लाए।")
d("nagpanchami", "garland", "leaf", "Nag Panchami", "नाग पंचमी", S+"নাগ পঞ্চমী", O+"ନାଗ ପଞ୍ଚମୀ", "May we live gently with every living thing.", "हम हर जीव के साथ दया से रहें।")
d("rakshabandhan", "rakhi", "cream", "Raksha Bandhan", "रक्षाबंधन", S+"রাখি বন্ধন", O+"ରକ୍ଷା ବନ୍ଧନ", "To the thread that keeps brothers and sisters close, near or far.", "उस धागे के नाम जो भाई-बहन को पास रखता है, चाहे वे कितनी भी दूर हों।")
d("kajariteej", "moon", "leaf", "Kajari Teej", "कजरी तीज", S+"কজরী তীজ", O+"କଜରୀ ତୀଜ", "May your home hear many songs this season.", "इस ऋतु में आपके घर में गीत गूँजते रहें।")
d("janmashtami", "feather", "night", "Janmashtami", "जन्माष्टमी", S+"জন্মাষ্টমী", O+"ଜନ୍ମାଷ୍ଟମୀ", "Jai Shri Krishna. May his flute bring joy to your home tonight.", "जय श्री कृष्ण। आज रात उनकी बाँसुरी आपके घर में आनंद लाए।")
d("hartalika", "garland", "leaf", "Hartalika Teej", "हरतालिका तीज", S+"হরতালিকা তীজ", O+"ହରିତାଳିକା ତୀଜ", "May Shiva and Parvati bless your home with affection.", "शिव-पार्वती आपके घर में स्नेह बनाए रखें।")
d("ganeshchaturthi", "toran", "cream", "Ganesh Chaturthi", "गणेश चतुर्थी", S+"গণেশ চতুর্থী", O+"ଗଣେଶ ଚତୁର୍ଥୀ", "Ganpati Bappa Morya. May he be welcome in your home and stay in your heart.", "गणपति बप्पा मोरया। बप्पा आपके घर पधारें और मन में बसे रहें।")
d("rishipanchami", "lotus", "cream", "Rishi Panchami", "ऋषि पंचमी", S+"ঋষি পঞ্চমী", O+"ଋଷି ପଞ୍ଚମୀ", "With respect to the seven sages and all who kept knowledge alive.", "सप्तऋषियों और ज्ञान को सँजोने वाले सभी को नमन।", True)
d("radhaashtami", "lotus", "cream", "Radha Ashtami", "राधा अष्टमी", S+"রাধা অষ্টমী", O+"ରାଧା ଅଷ୍ଟମୀ", "Radhe Radhe. May love without asking fill your home.", "राधे राधे। निश्छल प्रेम आपके घर में भरा रहे।")
d("anantchaturdashi", "wheel", "saffron", "Anant Chaturdashi", "अनंत चतुर्दशी", S+"অনন্ত চতুর্দশী", O+"ଅନନ୍ତ ଚତୁର୍ଦ୍ଦଶୀ", "Until next year, Bappa. May his blessing remain with you.", "बप्पा, अगले बरस फिर आइए। आपकी कृपा हम पर बनी रहे।")
d("navratri", "kalash", "cream", "Navratri", "शारदीय नवरात्रि", S+"নবরাত্রি", O+"ନବରାତ୍ରି", "May the nine nights bring you strength, song and light.", "ये नौ रातें आपको शक्ति, गीत और प्रकाश दें।")
d("durgaashtami", "lotus", "maroon", "Durga Ashtami", "दुर्गा अष्टमी", S+"দুর্গাষ্টমী", O+"ଦୁର୍ଗାଷ୍ଟମୀ", "Jai Mata Di. May the Mother keep you brave and kind.", "जय माता दी। माँ आपको साहस और करुणा दें।")
d("mahanavami", "lotus", "saffron", "Maha Navami", "महानवमी", S+"মহানবমী", O+"ମହାନବମୀ", "Jai Mata Di. May the ninth day find your family together.", "जय माता दी। नवमी पर आपका परिवार साथ हो।")
d("dussehra", "toran", "maroon", "Dussehra", "विजयादशमी", S+"বিজয়া", O+"ଦଶହରା", "May what is good in us win a little more each day.", "हमारे भीतर का अच्छा हर दिन थोड़ा और जीते।")
d("sharadpurnima", "moon", "night", "Sharad Purnima", "शरद पूर्णिमा", S+"শরৎ পূর্ণিমা", O+"କୁମାର ପୂର୍ଣ୍ଣିମା", "May tonight's moon find you with kheer and good company.", "आज का चाँद आपको खीर और अपनों के साथ मिले।")
d("karwachauth", "moon", "maroon", "Karwa Chauth", "करवा चौथ", S+"করবা চৌথ", O+"କରବା ଚୌଥ", "May the moon rise early and your home stay full of love.", "चाँद जल्दी दिखे और घर में प्रेम बना रहे।")
d("ahoiashtami", "crescent", "maroon", "Ahoi Ashtami", "अहोई अष्टमी", S+"অহোই অষ্টমী", O+"ଅହୋଇ ଅଷ୍ଟମୀ", "May Ahoi Mata's blessing be with your children.", "अहोई माता की कृपा आपके बच्चों पर बनी रहे।", True)
d("dhanteras", "diya", "maroon", "Dhanteras", "धनतेरस", S+"ধনতেরস", O+"ଧନତେରସ", "May your home have good health, honest work and enough to share.", "आपके घर में स्वास्थ्य, ईमानदारी की कमाई और बाँटने योग्य समृद्धि हो।")
d("narakchaturdashi", "diya", "night", "Choti Diwali", "छोटी दिवाली", S+"ছোট দীপাবলি", O+"ଛୋଟ ଦିୱାଳି", "The first lamps are lit. Come home early.", "पहले दीये जल गए हैं। आज घर जल्दी आइए।")
d("diwali", "diya", "maroon", "Diwali", "दीपावली", S+"দীপাবলি", O+"ଦୀପାବଳି", "May the lamps bring light to your home and peace to everyone in it.", "दीपों का प्रकाश आपके घर को रोशन करे और सबको शांति दे।")
d("govardhan", "garland", "saffron", "Govardhan Puja", "गोवर्धन पूजा", S+"গোবর্ধন পূজা", O+"ଗୋବର୍ଦ୍ଧନ ପୂଜା", "With thanks for food, cattle and the hills that keep us.", "अन्न, गोधन और हमें सँभालने वाले पर्वतों के प्रति आभार।")
d("bhaidooj", "rakhi", "maroon", "Bhai Dooj", "भाई दूज", S+"ভাই ফোঁটা", O+"ଭାଇ ଦୁଜ", "To brothers and sisters, and to all the years of teasing.", "भाई-बहन के स्नेह और बरसों की मीठी नोक-झोंक के नाम।")
d("chhath", "sun", "maroon", "Chhath", "छठ पूजा", S+"ছট পূজা", O+"ଛଠ ପୂଜା", "Jai Chhathi Maiya. May your offering at the water be accepted.", "जय छठी मैया। जल में खड़े होकर दिया आपका अर्घ्य स्वीकार हो।")
d("tulsivivah", "toran", "leaf", "Tulsi Vivah", "तुलसी विवाह", S+"তুলসী বিবাহ", O+"ତୁଳସୀ ବିବାହ", "May the tulsi in your courtyard stay green all year.", "आपके आँगन की तुलसी वर्ष भर हरी रहे।")
d("kartikpurnima", "diya", "night", "Kartik Purnima", "कार्तिक पूर्णिमा", S+"কার্তিক পূর্ণিমা", O+"କାର୍ତ୍ତିକ ପୂର୍ଣ୍ଣିମା", "May every lamp set on the water carry a good wish.", "जल पर रखा हर दीप एक शुभ कामना लेकर जाए।")
d("kaalbhairav", "wheel", "night", "Kaal Bhairav Jayanti", "काल भैरव जयंती", S+"কাল ভৈরব জয়ন্তী", O+"କାଳ ଭୈରବ ଜୟନ୍ତୀ", "May we spend our time well and with courage.", "हम अपना समय साहस के साथ और अच्छे कामों में लगाएँ।", True)
d("dattatreya", "moon", "cream", "Dattatreya Jayanti", "दत्तात्रेय जयंती", S+"দত্তাত্রেয় জয়ন্তী", O+"ଦତ୍ତାତ୍ରେୟ ଜୟନ୍ତୀ", "May we go on learning from everything around us.", "हम अपने आसपास की हर वस्तु से सीखते रहें।", True)
# ---- every month ----
d("ekadashi", "lotus", "saffron", "Ekadashi", "एकादशी", S+"একাদশী", O+"ଏକାଦଶୀ", "Om Namo Bhagavate Vasudevaya. May the day be light and peaceful.", "ॐ नमो भगवते वासुदेवाय। आपका दिन सहज और शांत हो।", True)
d("purnima", "moon", "night", "Purnima", "पूर्णिमा", S+"পূর্ণিমা", O+"ପୂର୍ଣ୍ଣିମା", "May the full moon bring you a calm evening.", "पूर्णिमा का चाँद आपको शांत संध्या दे।", True)
d("pradosh", "crescent", "maroon", "Pradosh Vrat", "प्रदोष व्रत", S+"প্রদোষ ব্রত", O+"ପ୍ରଦୋଷ ବ୍ରତ", "Om Namah Shivaya. May this evening's prayer bring you peace.", "ॐ नमः शिवाय। आज की संध्या आराधना आपको शांति दे।", True)
d("sankashti", "moon", "saffron", "Sankashti Chaturthi", "संकष्टी चतुर्थी", S+"সংকষ্টী চতুর্থী", O+"ସଂକଷ୍ଟୀ ଚତୁର୍ଥୀ", "Om Gan Ganapataye Namah. May your work go smoothly.", "ॐ गं गणपतये नमः। आपके कार्य सहज हों।", True)
d("vinayaka", "toran", "saffron", "Vinayaka Chaturthi", "विनायक चतुर्थी", S+"বিনায়ক চতুর্থী", O+"ବିନାୟକ ଚତୁର୍ଥୀ", "Om Gan Ganapataye Namah. May every good beginning be blessed.", "ॐ गं गणपतये नमः। हर शुभ आरंभ पर कृपा हो।", True)
d("shivaratri", "crescent", "night", "Masik Shivaratri", "मासिक शिवरात्रि", S+"মাসিক শিবরাত্রি", O+"ମାସିକ ଶିବରାତ୍ରି", "Om Namah Shivaya. May the night be quiet and kind.", "ॐ नमः शिवाय। आज की रात शांत और मंगलमय हो।", True)
d("durgashtami", "lotus", "maroon", "Durgashtami", "दुर्गाष्टमी", S+"দুর্গাষ্টমী", O+"ଦୁର୍ଗାଷ୍ଟମୀ", "Jai Mata Di. May the Mother's blessing be on your home.", "जय माता दी। माँ की कृपा आपके घर पर बनी रहे।", True)
d("sankranti", "sun", "cream", "Sankranti", "संक्रांति", S+"সংক্রান্তি", O+"ସଂକ୍ରାନ୍ତି", "The Sun enters a new sign today. May the month be a good one.", "आज सूर्य नई राशि में प्रवेश कर रहे हैं। यह मास मंगलमय हो।", True)
# ---- days of the civil calendar ----
FIXED = {"newyear": "01-01", "republicday": "01-26", "independenceday": "08-15", "christmas": "12-25"}
d("newyear", "sun", "saffron", "New Year", "नव वर्ष", S+"নববর্ষ", O+"ନବବର୍ଷ", "May the first morning of the year be a calm one.", "वर्ष की पहली सुबह शांत और सुंदर हो।", kind="fixed")
d("republicday", "garland", "leaf", "Republic Day", "गणतंत्र दिवस", "প্রজাতন্ত্র দিবসের শুভেচ্ছা", "ସାଧାରଣତନ୍ତ୍ର ଦିବସର ଶୁଭେଚ୍ଛା", "With respect for the Constitution and for one another.", "संविधान और एक-दूसरे के प्रति सम्मान के साथ।", kind="fixed")
d("independenceday", "kite", "cream", "Independence Day", "स्वतंत्रता दिवस", "স্বাধীনতা দিবসের শুভেচ্ছা", "ସ୍ୱାଧୀନତା ଦିବସର ଶୁଭେଚ୍ଛା", "With thanks to all who made this day possible.", "जिनके कारण यह दिन संभव हुआ, उन सबको नमन।", kind="fixed")
d("christmas", "crescent", "leaf", "Christmas", "क्रिसमस", S+"বড়দিন", O+"ବଡ଼ଦିନ", "May your home be warm and full of friends.", "आपका घर स्नेह और मित्रों से भरा रहे।", kind="fixed")
for k, v in FIXED.items(): D[k]["on"] = v
D["christmas"]["art"] = "diya"
# ---- a family's own days ----
own = dict(kind="own")
d("birthday", "garland", "cream", "Happy Birthday", "जन्मदिन", S+"জন্মদিন", O+"ଜନ୍ମଦିନ", "May the year ahead be kind to you.", "आने वाला वर्ष आपके लिए मंगलमय हो।", **own)
d("birthtithi", "moon", "maroon", "Happy Birth Tithi", "जन्म तिथि", S+"জন্মতিথি", O+"ଜନ୍ମ ତିଥି", "Today is your birthday by the panchang. May the year ahead be kind to you.", "पंचांग के अनुसार आज आपका जन्मदिन है। आने वाला वर्ष मंगलमय हो।", **own)
d("wedding", "toran", "cream", "With joy on your wedding", "विवाह", "শুভ বিবাহ", "ଶୁଭ ବିବାହ", "May your home be full of patience, laughter and love.", "आपका घर धैर्य, हँसी और प्रेम से भरा रहे।", **own)
d("anniversary", "garland", "maroon", "Happy Anniversary", "विवाह वर्षगाँठ", "শুভ বিবাহবার্ষিকী", "ଶୁଭ ବିବାହ ବାର୍ଷିକୀ", "To the years behind you and the ones to come, together.", "बीते वर्षों को और आने वाले साथ को प्रणाम।", **own)
d("griha", "kalash", "saffron", "Welcome to your new home", "गृह प्रवेश", S+"গৃহপ্রবেশ", O+"ଗୃହ ପ୍ରବେଶ", "May every room hear good news.", "घर के हर कोने में शुभ समाचार सुनाई दें।", **own)
d("naming", "lotus", "cream", "For the little one's naming day", "नामकरण", S+"নামকরণ", O+"ନାମକରଣ", "May the name be carried with joy.", "यह नाम आनंद से जिया जाए।", **own)
d("venture", "diya", "saffron", "Good wishes for your new work", "नए कार्य", S+"আরম্ভ", O+"ଆରମ୍ଭ", "May it begin well and be honest work.", "आरंभ शुभ हो और कार्य सच्चा रहे।", **own)
d("any", "wheel", "maroon", "With good wishes", "शुभकामनाएँ", "শুভেচ্ছা", "ଶୁଭେଚ୍ଛା", "May the day go well for you and your family.", "आपका और आपके परिवार का दिन शुभ हो।", **own)
D["ugadi"]["under"]["en"] = "Ugadi and Gudi Padwa"; D["venture"]["under"]["hi"] = "के लिए शुभकामनाएँ"
# sentences that suit any day; Bengali and Odia have only these until a native reader has written more
ANY = {"en": ["With good wishes to you and your family.", "May there be peace at home and joy in small things."],
       "hi": ["आपको और आपके परिवार को मेरी ओर से शुभकामनाएँ।", "घर में शांति रहे और छोटी-छोटी बातों में आनंद मिले।"],
       "bn": ["আপনাকে ও আপনার পরিবারকে শুভেচ্ছা।"], "or": ["ଆପଣଙ୍କୁ ଓ ଆପଣଙ୍କ ପରିବାରକୁ ଶୁଭେଚ୍ଛା।"]}
DEAR = {"en": "Dear {n},", "hi": "प्रिय {n},", "bn": "প্রিয় {n},", "or": "ପ୍ରିୟ {n},"}
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
json.dump({"version": 1, "review": {"en": "pending", "hi": "pending", "bn": "native-pending", "or": "native-pending"}, "none": ["sarvapitru", "shraddha", "amavasya"], "greetings": D, "any": ANY, "dear": DEAR},
          open(os.path.join(ROOT, "content", "greetings.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print(len(D), "greetings")
