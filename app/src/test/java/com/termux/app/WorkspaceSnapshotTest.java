package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Arrays;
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
}
