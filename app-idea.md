# Mobile Computing project

- **App name:** Travel journal
- **One-line pitch:** The app lets the user keep their holiday itinerary and memories organized, anywhere, anytime
- **The problem:** Most of the time travellers use multiple solutions in order to store the important info and they get mixed up or unaccesible when the network connection is lost
- **Target users:** People who are always on-the-go and need need to keep track of their travel details while using transportation with limited access to the Internet (airplane, train, etc.)

## The prototype scope

- **Core screen(s):** The main app page shows the global statistics since the moment the user started using it (how many trips have been taken, how many countries have been visited so far, how many memories have been stored - pictures, videos, etc.) and the list of the latest visits; at the bottom of this screen lies the main menu, from where the user can select the "Journal" and "Map" pages to navigate to. The "Journal" screen lets the user select a certain day and visualize the notes that were written then, with the ability to add new ones. The "Map" section show the exact places the user visited, offer nearby suggestions to go to based on the current location and lets create a "Future visits" list. Optionally, the user can analyze both the visited locations and planned stops based on the distance towards them, using an interactive map and GPS-retrieved information
- **The main data that the app works with:** Files created in a given place (photos, videos) and notes about the trip
- **Stored data information:** title, date, location, notes' content, pictures, videos

## The data

- **What records does the app create or collect?** The app both creates and stores text and multimedia files in an organized and easy-to-follow manner
- **Where does data come from?** User input (including manually entered locations), the camera, and GPS coordinates collected during a recording session; during the active run of a GPS-based foreground service, the application collects the current location coordinates and processes them locally to identify potential stops (longer stays in a specific place); by doing this, it would detect when a user has made such a visit and suggest creating a journal entry for that place, by grouping nearby positions over time; the locations can be inserted manually by the user too
- **Where does data need to go?** Journal entries and their associated data are stored primarily on the device, remaining accessible and editable without Internet connectivity; backup copies are sent to a remote server when synchronization conditions are met, with the help of a background synchronization mechanism (making use of Android's power-saving facilities via WorkManager when an unmetered network is detected) 

## Mobile-computing framing

- **What must persist on the device:** Journal entries and their associated data, including notes, locations, and multimedia files, whether or not they have already been backed up
- **What crosses the network:** Backup copies of locally stored journal entries and their associated data. WorkManager handles synchronization in the background when an unmetered network, such as Wi-Fi, is available, while respecting Android's power-saving facilities
- **What must still work with no signal:** The user can still create, view, and edit entries. They can enter a location manually and use already stored locations. GPS also does not inherently require a network connection, though obtaining a position may be slower or unavailable in some conditions. The app must handle that case gracefully
- **Computations' placement:** During a user-started recording session (a foreground service is running), GPS coordinates are processed locally to identify potential stops by grouping nearby positions over time. When a longer stay is detected, the app can suggest creating a journal entry for that place by showing POST_NOTIFICATIONS if no related entry is locally present. Keeping this processing on the device avoids unnecessary location-data transmission, improves privacy, and allows the feature to work offline. The stop-detection and measurement heuristics must balance detection accuracy against battery consumption. If the location is new, the app retrieves multiple raw traces and filters low-accuracy points, aiming to increase the precision and recall of the calculations; if there are similar entries already found in the database, the app decides if it uses them or if they can be updated in order to increase the precision before continuing with the distance computations towards another destination

Note: A deep-dive of the location computation feature will be developed in a SYSTEMS.md file
