# Reviews and roadmap of the apps

What each review found, what was done, and what comes next. Newest round first. The long-term plan is `PLAN.md`; what each app does on each system is `platforms.md`. The reviewers are roles played by Claude: none of this is an approval by Shashwata Baliga.

A round ends when the developer, the astrologer and the designer have looked at the apps afresh. The loop ends when a round finds no blocker and nothing important on any system that can be tested, and what is left needs a person or a real device.

## Round 4, 25 December 2026: a fresh look at the greetings and the disputed dates

By the astrologer and the designer, both played by Claude, from the texts, the code, pictures of the cards and dates worked out for Indore. One blocker, 45 important things, 22 small ones.

| Finding | Weight | State |
|---|---|---|
| The Makar Sankranti card could never come up; that day got a general Sankranti card | blocker | fixed, tested |
| The note on Holika Dahan named the next evening even in years when the fire is lit the same night; Holi had no note at all | important | fixed, tested for 2025, 2026 and 2027 |
| Kartik Purnima and Janmashtami did not say which part of the day belongs to which date | important | fixed |
| Cheerful cards were offered in the ancestors' fortnight | important | fixed: none from Bhadrapada Purnima to Sarva Pitru Amavasya |
| Days missing: Dev Uthani, Chaitra Navratri, Guru Nanak Jayanti, Lohri, Pongal, Baisakhi, Vishwakarma Puja; Dol, Kali Puja, Pana Sankranti and Raja for Bengali and Odia readers | important | added; the named Ekadashis carry their own names |
| Dev Uthani Ekadashi stood in the lists under its bare key | found on the way | fixed |
| Wrong or stiff words (about 30) | important and small | changed, all still drafts for her and for native readers |
| Typed words were lost by changing the language or the day; the design and colours were forgotten | important | fixed: kept for each day and language, with "Start afresh" |
| A card "with your photo" could go out without one | important | fixed, tested |
| Message, phone and work too small in a chat; long words shrank without a warning | important | larger, with a count and a warning; tap the card to see it large |
| Neighbouring festivals looked the same; Holika Dahan had the picture of Holi | important | fixed, with a drawn fire and a night of stars, and a test |
| Logos were cut to a circle | important | a logo stays whole, on cards and on reports |
| Cards could be prepared only 45 days ahead | important | "More days" gives the whole year |
| Sending to many clients meant finding each by hand | important | search, a tick, "Next: name"; the names stay in the locked file |
| The number on the card could not be tapped | important | the words can go with the picture (Android, iPhone) |
| The page for a file that will not open answered out of sight | important | fixed |
| iPhone and iPad apps closed by themselves | blocker | cause found: two versions of a date library in one app; fixed, both stay open on a simulated iPhone 16 and iPad Air |

Left from this round: Poila Boishakh (the Bengali rule for the date needs a Bengali almanac), Mahavir Jayanti, Ganga Dussehra, Narasimha Jayanti and Onam (each needs a rule in the engine first), Hanuman Jayanti on Pana Sankranti in Odisha.

## Round 3, 25 December 2026: product review, and a comparison with other apps

From a strict product review of draft PR 7 and a comparison with Drik Panchang, two Hindu Calendars, Kalnirnay, AstroSage, Jagannatha Hora, Parashara's Light, Dhruv, Brands.live and Easy Brand. The comparison read their store pages, sites and about 45 visible user reviews; no rival app was run. Drik's greeting pages and Google Play itself could not be read.

| Finding | Weight | State |
|---|---|---|
| Bringing back a backup replaced newer charts of the same client without a word | critical | fixed: nothing here is ever replaced, a differing chart comes in beside it, marked; tested with a changed chart |
| A damaged or forgotten chart file was a dead end | major | fixed: the copy from before the last change, a backup, or an empty start; the old file is always kept; tested |
| Dates that lists disagree on looked settled (Janmashtami, Sharad and Kartik Purnima 2027, Holika Dahan) | major | fixed: the page names the other day and why; which one leads is hers to decide (D-003, D-014) |
| The privacy text covered only the Android Panchang | minor | fixed |
| Bengali and Odia were called complete in one place and partial in another | minor | fixed: partial everywhere (below) |
| No cards for auspicious days | asked for | done: "Greetings" in both apps |
| Reports carried a name and nothing else | behind Dhruv | done: letterhead with photo or logo, work, phone, address, shared with the greeting cards |
| New Year, Republic Day, Independence Day, Christmas | missing | done, as cards |

**Where the apps lead:** no ads, account or network; a reason for each festival date, with the time to break an Ekadashi fast; clients' charts in a locked file; the same apps on phones, tablets and every kind of computer; the date and the puja time on a greeting card, worked out by the almanac.

**Bengali and Odia:** names of days, limbs and festivals and the titles of the cards are drafted; the screens, the guide and the messages are English until a native writer supplies them. The apps say so.

## Next, in this order

1. iPhone and iPad: a widget tapped while Panchang is closed opens today instead of the page of its day. With the app running it works.
2. A fresh round by all three reviewers over the changes above, until nothing important is left.
3. Dur Muhurta, Varjyam, Amrit Kaal, and the good yogas (Sarvartha Siddhi and others) with the day's times. She confirms the rules.
4. A typed place in Panchang, as the Workbench has.
5. Puja windows: Ghatasthapana, Sankranti Punya Kaal, the lagna for Diwali.
6. A date or a festival into the phone's calendar.
7. A family's own events, each year by tithi or by date.
8. Days for weddings, house entry and vehicles through a year. She chooses the conditions.
9. Workbench: a table of aspects and arudhas; then Varshaphal (solar return, Muntha, year lord); more dashas; Jagannatha Hora files.
10. Vrat katha, short and in our own words.
11. Gujarati and Marathi, once Bengali and Odia are whole.

Left out on purpose: predictions of death or illness, fear, ads, accounts, machine-made fortune-telling, a marketplace of astrologers, selling remedies.

## Rounds 1 and 2, 24 December 2026

About 90 findings, then a second look by the astrologer and the designer. The corrections are described in `methods/known-differences.md`, D-016 to D-020, and in `../STATUS.md`.
