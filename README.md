# Travel Journal

The app lets users record and organise travel-related information - such as notes and photos - around visited locations and places. Locations can be entered manually or obtained through GPS. Journal entries remain accessible and editable without an internet connection because they are stored primarily on the device; a remote server stores backup copies.

## Chosen Technical Direction

- **Language:** Kotlin
- **UI framework:** Jetpack Compose (Material 3)
- **Minimum SDK:** 26
- **Target SDK:** 37
- **Build system:** Gradle (Kotlin DSL)

## Screens

- **Home:** shows aggregate statistics since the user started using the app (how many trips taken, countries visited, media files stored) and the list of recent visits.
- **Journal:** lets the user select a date and view or add entries and associated information recorded for that day and place.
- **Map:** shows saved locations, lets the user build a "Future visits" list, and calculates the approximate straight-line distance from the current device location to a saved place. Locations can be supplied manually or obtained through GPS.

## Offline behaviour

- The user can still create, view, and edit entries with no signal.
- Location can be entered manually if GPS is unavailable.
- GPS does not inherently require a network connection, though acquiring a position may be slower or unavailable in some conditions - the app handles that case.
- During a user-started recording session, GPS positions are processed on the device, so potential-stop detection can work without transmitting location data or requiring internet access.
- WorkManager backs up unsynced journal data in the background when an unmetered network, such as Wi-Fi, is available, while taking Android's power-saving facilities into account.

## The data

- **What records does the app create or collect?** The app creates journal entries containing notes, photos, and other associated travel information, organised around visited locations and places. During a recording session, it also collects GPS coordinates used to detect potential stops.
- **Where does data come from?** Direct user input, manually entered locations, the camera, and GPS coordinates collected during a recording session.
- **Where does data need to go?** Journal entries and associated data are stored primarily on the device. Backup copies are synchronized to a remote server when the required network conditions are met.

## Mobile-computing framing

- **What must persist on the device:** Journal entries and their associated data, including notes, locations, and multimedia files, whether or not they have already been backed up.
- **What crosses the network:** Backup copies of journal entries and their associated data. WorkManager performs this synchronization in the background when an unmetered network, such as Wi-Fi, is available, while respecting Android's power-saving facilities. Raw GPS positions used for stop detection are processed locally rather than sent for that purpose.
- **What must still work with no signal:** The user can still create, view, and edit entries. They can enter a location manually and use already stored locations. GPS also does not inherently require a network connection, though obtaining a position may be slower or unavailable in some conditions. The app must handle that case gracefully.
- **Computations' placement:** During a user-started recording session, the app processes GPS coordinates locally and groups nearby positions over time to identify potential stops. After detecting a longer stay, it can suggest creating a journal entry for that place. On-device processing avoids unnecessary location-data transmission, improves privacy, and keeps the feature available offline. The measurement and stop-detection heuristics must balance detection accuracy against battery consumption. The app also calculates straight-line distances to saved coordinates locally (e.g., using Android's distance utilities or the Haversine formula).

## Quick Start

1. Clone the repository.
2. Open the project in Android Studio.
3. Connect a physical device or start an emulator running API 26 or higher.
4. Build and run the `app` module.

## Repository Layout

- `app/`: Android application module.
- `app-idea.md`: initial application concept and scope definition.
- `reflection.md`: prototype reflection and gap analysis.
- `AI-USE-LOG.md`: log of AI-assisted development sessions.

## Team members

- Arpășanu Emilia-Oana - SSA2
- Eremia Silvia - SSA2
- Mogodeanu Claudiu - SSA2

## Ownership Areas

- Architecture - Claudiu
- Networking - Emilia
- Persistence - Silvia
