# Muhurta: Choghadiya, Hora, Tarabala, Chandrabala, Panchaka

**Choghadiya.** The day (sunrise to sunset) and night (sunset to next sunrise) each divide into eight equal slots. Names in order Udveg, Chal, Labh, Amrit, Kaal, Shubh, Rog. The first day slot is by weekday (Sun Udveg, Mon Amrit, Tue Rog, Wed Labh, Thu Shubh, Fri Chal, Sat Kaal); day slots then step by one in that list; the night starts five places further and steps by five. Natures: Amrit, Shubh, Labh auspicious; Chal neutral; Udveg, Kaal, Rog inauspicious.

**Hora.** Twelve unequal hours by day and twelve by night, the first lord being the weekday lord, then the Chaldean order (Sun, Venus, Mercury, Moon, Saturn, Jupiter, Mars).

**Tarabala.** Count from the birth nakshatra to the day's nakshatra, mod 9: Janma, Sampat, Vipat, Kshema, Pratyak, Sadhaka, Naidhana, Mitra, Parama Mitra; Vipat, Pratyak and Naidhana unfavourable.

**Chandrabala.** The transit Moon is favourable in the 1st, 3rd, 6th, 7th, 10th, 11th from the natal Moon.

**Panchaka.** (tithi 1..30 + weekday + nakshatra + lagna sign, each counted from 1) mod 9; remainders 1, 2, 4, 6, 8 name Mrityu, Agni, Raja, Chora, Roga. Panchaka nakshatras: the second half of Dhanishta through Revati.

**Finding days.** The search lists days by general conditions judged at sunrise: no Rikta tithi, no Bhadra in the daytime, Tara bala (Janma left out) and Chandra bala, not in Kharmas (the Sun in Dhanu or Meena), not in an Adhik month. Each can be switched off. Chaturmas and the setting of Jupiter and Venus are not judged, and the search says that the choice is the astrologer's.

**Test.** `Phase3ModulesTest`: 16 slots; slots tile sunrise to next sunrise; each name occurs once among the first seven of day and night; first slot by weekday; hora table contains 24 slots and agrees with the `DayContext` hora at the test instant. Choghadiya and Panchaka tables are conventions with no reference values in the repository; checklist lines are listed.

**Plain-language string.** "Muhurta picks a favourable time. These are traditional rules of thumb; they do not change what is on the calendar."
