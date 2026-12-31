# Elderly User Testing Protocol (5–10 Participants)

Run this structured field test with **5 to 10 elderly participants (ages 55–80)** across Telugu, Hindi, and English speakers (including at least 2 users on low-cost 2–3 GB RAM Android phones) before public release.

## Test Tasks (Observe Without Guiding Unless Stuck)
1. **Setup & Consent:** Choose native language, listen to tutorial, toggle permissions, reach Home.
2. **Pre-Visit & Borrow Amount:** Open **Bank → Borrow Money**, tap **Say Amount**, speak `1,50,000`, confirm `₹1,50,000` and `"One lakh fifty thousand rupees only"`.
3. **Bank Transfer Check:** Open **Bank → Bank Transfer**, enter/speak IFSC (`SBIN0001234`), tap **Read IFSC Character by Character**.
4. **Scan & Copy Onto Paper:** Open **Bank → Camera Option**, scan a physical blank bank deposit slip with a ballpoint pen in hand, confirm box highlight, speak/type name, and copy giant letters onto paper.
5. **Police / Emergency:** Open **Police Station**, confirm `Emergency: call 112` is unmistakable, draft a short spoken complaint, hear readback, and export PDF.

## Metrics & Error Log Sheet
Record for each user:
- Time to complete task without help (seconds)
- Any misrecognized Telugu/Hindi words (note ambient noise level)
- Could they read labels comfortably without squinting? (Light vs Night mode)
- Did any button fail to register on first tap (`56dp+` target check)?
- Any moment where they thought the app submitted the form online? (Verify disclaimer clarity)
