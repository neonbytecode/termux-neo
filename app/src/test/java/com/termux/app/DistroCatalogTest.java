package com.termux.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

public class DistroCatalogTest {

    // proot-distro: a name starts with a letter or digit and may contain letters, digits, _ . -
    private static final Pattern VALID_NAME = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9_.-]*$");

    @Test
    public void hasTheMajorDistributions() {
        Set<String> names = new HashSet<>();
        for (DistroCatalog.Distro d : DistroCatalog.all()) names.add(d.name);
        for (String expected : new String[]{"ubuntu", "debian", "alpine", "fedora", "archlinux", "kali", "opensuse-leap", "almalinux", "rocky", "gentoo"}) {
            assertTrue("missing " + expected, names.contains(expected));
        }
    }

    @Test
    public void namesAreValidAndUnique() {
        Set<String> names = new HashSet<>();
        for (DistroCatalog.Distro d : DistroCatalog.all()) {
            assertTrue(d.name, VALID_NAME.matcher(d.name).matches());
            assertTrue("duplicate name " + d.name, names.add(d.name));
        }
    }

    @Test
    public void imagesAreUniqueAndLookLikeDockerReferences() {
        Set<String> images = new HashSet<>();
        for (DistroCatalog.Distro d : DistroCatalog.all()) {
            assertTrue("duplicate image " + d.image, images.add(d.image));
            assertTrue(d.image, d.image.matches("^[a-z0-9]+(/[a-z0-9._-]+)*:[A-Za-z0-9._-]+$"));
            assertTrue(d.label, !d.label.trim().isEmpty());
        }
    }

    @Test
    public void imagesWithoutArm64BuildsAreNotListed() {
        // Verified on Docker Hub: these are amd64-only, so they cannot run on an Android phone.
        for (DistroCatalog.Distro d : DistroCatalog.all()) {
            assertTrue(d.image, !d.image.equals("archlinux:latest") && !d.image.equals("archlinux/archlinux:latest")
                && !d.image.equals("voidlinux/voidlinux:latest"));
        }
        assertEquals(20, DistroCatalog.all().size());
    }
}
