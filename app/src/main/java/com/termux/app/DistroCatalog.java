package com.termux.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Linux distributions that can be installed with proot-distro, as Docker Hub images. Every entry was
 * checked to publish an <b>arm64</b> build (what Android phones run). Official {@code archlinux} and
 * {@code voidlinux} are x86-only on Docker Hub, and CentOS has no official image, so they are absent;
 * Arch is covered by the community ARM image.
 */
public final class DistroCatalog {

    /** One installable distribution. */
    public static final class Distro {
        /** Container name used with {@code --name}; letters, digits, {@code _ . -} only. */
        public final String name;
        public final String label;
        /** Docker Hub reference, with tag where it matters. */
        public final String image;

        Distro(String name, String label, String image) {
            this.name = name;
            this.label = label;
            this.image = image;
        }
    }

    private static final List<Distro> ALL;

    static {
        List<Distro> list = new ArrayList<>();
        list.add(new Distro("ubuntu", "Ubuntu 24.04", "ubuntu:24.04"));
        list.add(new Distro("ubuntu-22.04", "Ubuntu 22.04", "ubuntu:22.04"));
        list.add(new Distro("debian", "Debian 12", "debian:12"));
        list.add(new Distro("debian-sid", "Debian Sid (unstable)", "debian:sid"));
        list.add(new Distro("alpine", "Alpine 3.21", "alpine:3.21"));
        list.add(new Distro("alpine-edge", "Alpine Edge", "alpine:edge"));
        list.add(new Distro("fedora", "Fedora", "fedora:latest"));
        list.add(new Distro("almalinux", "AlmaLinux 9", "almalinux:9"));
        list.add(new Distro("rocky", "Rocky Linux 9", "rockylinux:9"));
        list.add(new Distro("opensuse-leap", "openSUSE Leap", "opensuse/leap:latest"));
        list.add(new Distro("opensuse-tumbleweed", "openSUSE Tumbleweed", "opensuse/tumbleweed:latest"));
        list.add(new Distro("kali", "Kali Linux (rolling)", "kalilinux/kali-rolling:latest"));
        list.add(new Distro("parrot", "Parrot Security", "parrotsec/core:latest"));
        list.add(new Distro("archlinux", "Arch Linux ARM (community image)", "menci/archlinuxarm:latest"));
        list.add(new Distro("gentoo", "Gentoo (stage3)", "gentoo/stage3:latest"));
        list.add(new Distro("amazonlinux", "Amazon Linux 2023", "amazonlinux:2023"));
        list.add(new Distro("oraclelinux", "Oracle Linux 9", "oraclelinux:9"));
        list.add(new Distro("photon", "Photon OS 5.0", "photon:5.0"));
        list.add(new Distro("nixos", "Nix (nixos/nix)", "nixos/nix:latest"));
        list.add(new Distro("busybox", "BusyBox", "busybox:latest"));
        ALL = Collections.unmodifiableList(list);
    }

    private DistroCatalog() {}

    public static List<Distro> all() {
        return ALL;
    }
}
