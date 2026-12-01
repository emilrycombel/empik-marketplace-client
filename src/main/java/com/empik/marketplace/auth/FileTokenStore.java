package com.empik.marketplace.auth;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.file.attribute.UserPrincipal;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

/**
 * Stores the key in a file. Writes go to an owner-only temp file that is then moved over the
 * target, so a crash never leaves a half-written key behind.
 */
public class FileTokenStore implements TokenStore {

    private final Path path;

    public FileTokenStore(Path path) {
        if (path == null) {
            throw new IllegalArgumentException("path must not be null");
        }
        this.path = path.toAbsolutePath();
    }

    @Override
    public Optional<String> load() {
        if (!Files.exists(path)) {
            return Optional.empty();
        }
        try {
            String token = Files.readString(path, StandardCharsets.UTF_8).strip();
            return token.isEmpty() ? Optional.empty() : Optional.of(token);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read API key from " + path, e);
        }
    }

    @Override
    public void save(String apiKey) {
        Path dir = path.getParent();
        Path tmp = null;
        try {
            Files.createDirectories(dir);
            if (posix()) {
                tmp = Files.createTempFile(dir, ".mirakl-token", ".tmp",
                        PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
            } else {
                tmp = Files.createTempFile(dir, ".mirakl-token", ".tmp");
                restrictToOwner(tmp);
            }
            Files.writeString(tmp, apiKey, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write API key to " + path, e);
        } finally {
            if (tmp != null) {
                try {
                    Files.deleteIfExists(tmp);
                } catch (IOException ignored) {
                    // best effort
                }
            }
        }
    }

    public Path getPath() {
        return path;
    }

    /**
     * On ACL file systems (Windows), replaces the inherited ACL with a single entry granting the
     * file's owner full access, before the key is written. The move keeps the file's own ACL.
     */
    private static void restrictToOwner(Path file) throws IOException {
        AclFileAttributeView view = Files.getFileAttributeView(file, AclFileAttributeView.class);
        if (view == null) {
            throw new IOException("Cannot restrict access to " + file + ": no POSIX or ACL support");
        }
        UserPrincipal owner = Files.getOwner(file);
        AclEntry ownerOnly = AclEntry.newBuilder()
                .setType(AclEntryType.ALLOW)
                .setPrincipal(owner)
                .setPermissions(EnumSet.allOf(AclEntryPermission.class))
                .build();
        view.setAcl(List.of(ownerOnly));
    }

    private static boolean posix() {
        return FileSystems.getDefault().supportedFileAttributeViews().contains("posix");
    }
}
