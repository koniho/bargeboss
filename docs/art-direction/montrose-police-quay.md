# Northwest police moorings

The holding area is a working section of Montrose's northwest seawall, not a
floating fenced pen. Six boats lie alongside the surveyed wall, with their
headings following its changing tangent. Bow and stern lines run to paired
shore bollards. The existing solid shore remains the collision boundary.

References consulted December 8, 2026:

- [Marassi Marina, ShibataFenderTeam](https://www.shibata-fender.team/en/references/references-detail/marassi-marina-alexandria-egypt-801.html): concrete marina edge, black protective fenders, and mooring hardware.
- [Small craft berthing facilities, Pile Buck](https://pilebuck.com/ferry-terminals-small-craft-berthing-facilities-manual-part-2/): cleats and fenders at berths, with protected harbor approaches.
- [Mooring basics, boats.com](https://prod-k8s.boats.com/how-to/tying-up-boats-mooring-basics/): alongside bulkhead mooring, dock lines and hull protection.

`PoliceQuay` derives six berths from `MontroseHarbor.COAST` segments 10–15.
Concrete coping, capped steel bollards, black fenders, access ladders and low
shoreside rails use shared rigid geometry. Bow/stern ropes use actual hull and
shore anchors. No duplicate land polygon, water fence, or texture atlas is added.

Delivery uses a clear outer approach before easing alongside. Roaming speeders
avoid the berth strip. Regenerate their route graph with `tools/WakeRouteAuthor.java`.

Review the production renderer with `tools/WakePatrolReview.java`, and the Android
`montrose-wake-pen-full` fixture. Disposable captures stay in ignored `out/`.
