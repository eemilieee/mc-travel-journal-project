# Mobile Computing project

- **App name:** Travel journal
- **One-line pitch:** The app lets the user keep their holiday itinerary and memories organized, anywhere, anytime
- **The problem:** Most of the time travellers use multiple solutions in order to store the important info and they get mixed up or unaccesible when the network connection is lost
- **Target users:** People who are always on-the-go and need need to keep track of their travel details while using transportation with limited access to the Internet (airplane, train, etc.)

## The prototype scope

- **Core screen(s):** The main app page shows the global statistics since the moment the user started using it (how many trips have been taken, how many countries have been visited so far, how many memories have been stored - pictures, videos, etc.) and the list of the latest visits; at the bottom of this screen lies the main menu, from where the user can select the "Journal" and "Map" pages to navigate to. The "Journal" screen lets the user select a certain day and visualize the notes that were written then, with the ability to add new ones. The "Map" section show the exact places the user visited, offer nearby suggestions to go to based on the current location and lets create a "Future visits" list; optionally, the user can see the approximate straight-line distance from the current device location to a preffered place
- **The main data that the app works with:** Files created in a given place (photos, videos) and notes about the trip
- **Stored data information:** title, date, location, notes' content, pictures, videos

## The data

- **What records does the app create or collect?** The app both creates and stores text and multimedia files in an organized and easy-to-follow manner
- **Where does data come from?** User input (including manually entered locations), the camera, and GPS coordinates collected during a recording session
- **Where does data need to go?** Journal entries and their associated data are stored primarily on the device. Backup copies are sent to a remote server when synchronization conditions are met

## Mobile-computing framing

- **What must persist on the device:** Journal entries and their associated data, including notes, locations, and multimedia files, whether or not they have already been backed up
- **What crosses the network:** Backup copies of locally stored journal entries and their associated data. WorkManager handles synchronization in the background when an unmetered network, such as Wi-Fi, is available, while respecting Android's power-saving facilities
- **What must still work with no signal:** The user can still create, view, and edit entries. They can enter a location manually and use already stored locations. GPS also does not inherently require a network connection, though obtaining a position may be slower or unavailable in some conditions. The app must handle that case gracefully
- **Computations' placement:** During a user-started recording session, GPS coordinates are processed locally to identify potential stops by grouping nearby positions over time. When a longer stay is detected, the app can suggest creating a journal entry for that place. Keeping this processing on the device avoids unnecessary location-data transmission, improves privacy, and allows the feature to work offline. The stop-detection and measurement heuristics must balance detection accuracy against battery consumption. For a saved entry that has coordinates, the app can also calculate its straight-line geographic distance from the current location on the device (e.g., using Android's distance utilities or the Haversine formula)
