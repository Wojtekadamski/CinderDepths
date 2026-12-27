# Integration test checklist (run against a disposable project before enabling cloud sync)

1. As anon, GET cinder_saves is denied; cinder_commit_save RPC is denied.
2. Create two disposable authenticated accounts A and B. A commits with expected_revision=0: gets revision 1. B sees zero rows.
3. B commits its own row; A cannot see it, and direct writes by A/B fail.
4. A submits expected_revision 0 again: conflict, no change to row. A submits expected_revision 1: revision 2. Simultaneous submissions at revision 2: one succeeds, other conflicts.
5. Negative records, oversize or malformed checkpoint, and null revisions are rejected.
6. Delete disposable user A through the administrator; A's row cascades and B's remains untouched.
7. App validates decoded checkpoints before restore (including checksum, map topology, skill/slot budget). No leaderboard ranking is trusted from these client-authored records.
