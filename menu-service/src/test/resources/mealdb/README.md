Recorded TheMealDB responses used instead of the real API in tests (NFR-9).
They follow TheMealDB's v1 JSON format (search.php and filter.php), trimmed
to the fields the adapter reads plus a few it must ignore.
