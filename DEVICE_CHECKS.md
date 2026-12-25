# Checks on a real phone

Twelve checks for the free Android app, about fifteen minutes. CI has already installed the release build on Android 8 and Android 16 emulators and walked through every tab; these are the things an emulator cannot judge.

1. Install the signed app and open it. **It opens on one page: language, Indore, a reminder switch, Begin.** Tap Begin. Today's date and tithi appear within a second or two.
2. Compare Today for Indore with a printed panchang or Drik Panchang. **Tithi, nakshatra, sunrise and Rahu Kaal agree within about two minutes.**
3. Turn on aeroplane mode, close the app fully and open it again. **Everything still works.**
4. More, Settings, City: type part of a town in English, then in Hindi. **It is found; Today changes to that place.** Set it back.
5. Change the language to Hindi. **Tabs, dates and names change at once, and no line is cut off.** Try Bengali: English parts carry a note.
6. Settings: turn on festival reminders and allow notifications. Then set the phone's clock to 06:55 on a day before a listed observance's morning has passed. **A reminder arrives, usually within fifteen minutes of 7:00.** Tap it: that observance's checklist opens. Set the clock back to automatic.
7. People: add a birthday with today's date in an earlier year. **The next date is shown as a full date with its tithi.** Delete it: the app asks first.
8. Restart the phone and do not open the app. **Reminders still arrive the next morning.**
9. Turn the phone sideways while a guide entry is open. **The same entry stays open.** Go back with the edge swipe: it returns one step at a time.
10. Set the phone's font size to the largest and look at Today, Dates and People. **Text wraps, nothing overlaps.**
11. Turn TalkBack on and swipe through Today and the calendar. **Each day is read as a date, its tithi and what falls on it; arrows say "Next day".**
12. More, Talk to Shashwata. **WhatsApp opens on the right number with a message starting "Via the app"; nothing is sent.** Look at the icon on the home screen, also with themed icons turned on.

For the desktop apps: open the installer on a Mac (one with Apple silicon, one with Intel if you have it) and a Windows computer once, start the app, pick a city, and for the Jyotish Workbench save one chart and make one PDF.

## Greetings (both apps)

1. More, Greetings: pick a coming day, add your name and phone, share to WhatsApp. Is the picture sharp in the chat, and can the smallest line be read?
2. With "Send the words too" on, do the words arrive as the caption?
3. Choose your own photo and a logo. Is the photo the right way up, and the logo whole?
4. Save picture: is it in the phone's gallery?

## Widgets (Android, iPhone, iPad)
1. Hold an empty part of the home screen, add **Panchang**, small and then wide or medium. **The tithi, the city and Rahu Kaal are those of the app, whole and not cut.**
2. Make the Android one as low as it goes, then the phone's text as large as it goes. **It says less, and nothing is cut.**
3. Look again after midnight without opening the app. **It shows the new day.**
4. Tap the next observance on the wide one. **That page opens.**
5. iPhone: add it to the Lock Screen. **Two or three readable lines.**

## Ubuntu Touch (OnePlus 6, 20.04)
1. Copy the two `.click` files for 20.04 to the phone and open them with UT Tweak Tool, or `pkcon install-local --allow-untrusted file.click`. **Both icons appear.**
2. Open each one. **The first screen is there within about ten seconds.** Time it: this is the slowest system.
3. Type in the city search and in the Workbench password. **The keyboard does not cover the field.**
4. Workbench: Report, make the PDF. **Ubuntu Touch asks where to put it.** Panchang: share a day.
5. Close the app, restart the phone. **City, people and charts are still there.**

## iPhone and iPad
After the first signed TestFlight build: the walk of the twelve checks above, the widgets, turning an iPad, and printing a report.
