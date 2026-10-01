package com.termux.app;

import java.util.ArrayList;
import java.util.List;

/**
 * Command palette entries for moving files between the phone and a computer, and for running a
 * remote shell. Credentials and destructive transfers are typed only, so the user can read the
 * path before it runs.
 */
public final class RemoteCatalog {

    /** These entries are long and mostly read-only, so they are marked search-only in the palette. */
    public static final boolean SEARCH_ONLY = true;

    private RemoteCatalog() {}

    public static List<ShellAction> items() {
        List<ShellAction> items = new ArrayList<>();

        // Remote shell.
        items.add(new ShellAction("Remote: Install openssh", "pkg install -y openssh", false));
        items.add(new ShellAction("Remote: Start the ssh server", "sshd", true));
        items.add(new ShellAction("Remote: Stop the ssh server", "pkill -x sshd", false));
        items.add(new ShellAction("Remote: Connect to a host…", "ssh ", false));
        items.add(new ShellAction("Remote: Show this device's SSH port", "echo $((6000 + $(whoami)))", true));
        items.add(new ShellAction("Remote: Copy a public key to a host…", "ssh-copy-id -p 8022 ", false));
        items.add(new ShellAction("Remote: Generate an SSH key pair", "ssh-keygen -t ed25519 -C '\"$(whoami)@android\"'", false));
        items.add(new ShellAction("Remote: List known hosts", "cat ~/.ssh/known_hosts 2>/dev/null", true));
        items.add(new ShellAction("Remote: Forget a known host…", "ssh-keygen -R ", false));

        // Copying files. rsync and scp are typed so a wrong path cannot overwrite anything unseen.
        items.add(new ShellAction("Remote: Copy a file to this device…", "scp -P 8022 ", false));
        items.add(new ShellAction("Remote: Send a file from this device…", "scp -P 8022 ", false));
        items.add(new ShellAction("Remote: Sync a folder from a host…", "rsync -avz -e 'ssh -p 8022' ", false));
        items.add(new ShellAction("Remote: Sync a folder to a host…", "rsync -avz --progress -e 'ssh -p 8022' ", false));
        items.add(new ShellAction("Remote: Preview a sync with a dry run", "rsync -avzn --delete -e 'ssh -p 8022' ", false));
        items.add(new ShellAction("Remote: Interactive file transfer", "sftp -P 8022 ", false));

        // Serving this device out to the network.
        items.add(new ShellAction("Remote: Serve a folder over HTTP", "python -m http.server 8000", true));
        items.add(new ShellAction("Remote: Stop the HTTP server", "pkill -f 'http.server'", false));
        // The netcat package installs a netcat-openbsd binary and no "nc", so these have to call
        // it by the name that is actually on the PATH.
        items.add(new ShellAction("Remote: Check an open port", "netcat-openbsd -zv ", false));
        items.add(new ShellAction("Remote: Receive a file with netcat", "netcat-openbsd -l -p 9000 > ", false));
        return items;
    }
}
