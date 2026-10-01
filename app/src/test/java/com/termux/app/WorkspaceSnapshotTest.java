package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class WorkspaceSnapshotTest {
    @Test public void roundTripsNamesWithoutDelimiterAmbiguity() {
        WorkspaceSnapshot original = new WorkspaceSnapshot("Dev & Ops", Arrays.asList("shell one", "api/%"));
        WorkspaceSnapshot decoded = WorkspaceSnapshot.decode(original.encode());
        assertEquals(original.name, decoded.name);
        assertEquals(original.sessionNames, decoded.sessionNames);
    }

    @Test public void rejectsUnknownOrBrokenFormats() {
        assertNull(WorkspaceSnapshot.decode(null));
        assertNull(WorkspaceSnapshot.decode("2\\nfuture"));
        assertNull(WorkspaceSnapshot.decode("1\\n%ZZ"));
    }

    @Test public void namedCatalogIgnoresCorruptionAndSortsNames() {
        Map<String, Object> values = new HashMap<>();
        values.put("last", new WorkspaceSnapshot("ignored", Arrays.asList("x")).encode());
        values.put("named:zeta", new WorkspaceSnapshot("zeta", Arrays.asList("z")).encode());
        values.put("named:Alpha", new WorkspaceSnapshot("Alpha", Arrays.asList("a")).encode());
        values.put("named:broken", "not a snapshot");
        List<WorkspaceSnapshot> snapshots = WorkspaceStore.decodeNamed(values);
        assertEquals(2, snapshots.size());
        assertEquals("Alpha", snapshots.get(0).name);
        assertEquals("zeta", snapshots.get(1).name);
    }
}
