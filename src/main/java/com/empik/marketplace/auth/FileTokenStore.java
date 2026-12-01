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
import java.nio.file.attribute.FileAttribute;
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
                UserPrincipal user = currentUser(dir);
                tmp = Files.createTempFile(dir, ".mirakl-token", ".tmp", ownerOnlyAcl(user));
                // Java cannot mark the DACL as protected, so Windows may still merge in access that the
                // directory grants by inheritance. Check the empty file and refuse to write the key if
                // anyone else can access it.
                requireOwnerOnly(tmp, user);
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
     * On ACL file systems (Windows), an {@code acl:acl} creation attribute granting only the given
     * user access. Windows may still add entries the directory passes on by inheritance, which
     * {@link #requireOwnerOnly} checks for before the key is written.
     */
    static FileAttribute<List<AclEntry>> ownerOnlyAcl(UserPrincipal user) {
        List<AclEntry> acl = List.of(AclEntry.newBuilder()
                .setType(AclEntryType.ALLOW)
                .setPrincipal(user)
                .setPermissions(EnumSet.allOf(AclEntryPermission.class))
                .build());
        return new FileAttribute<>() {
            @Override
            public String name() {
                return "acl:acl";
            }

            @Override
            public List<AclEntry> value() {
                return acl;
            }
        };
    }

    private static UserPrincipal currentUser(Path dir) throws IOException {
        if (!FileSystems.getDefault().supportedFileAttributeViews().contains("acl")) {
            throw new IOException("Cannot protect the API key in " + dir + ": no POSIX or ACL support");
        }
        return dir.getFileSystem().getUserPrincipalLookupService()
                .lookupPrincipalByName(System.getProperty("user.name"));
    }

    private static void requireOwnerOnly(Path file, UserPrincipal user) throws IOException {
        AclFileAttributeView view = Files.getFileAttributeView(file, AclFileAttributeView.class);
        if (view == null) {
            throw new IOException("Cannot read the access list of " + file);
        }
        List<UserPrincipal> others = otherPrincipalsWithAccess(view.getAcl(), user);
        if (!others.isEmpty()) {
            throw new IOException("Refusing to store the API key in " + file.getParent()
                    + ": the directory grants inherited access to " + others
                    + ". Use a directory only you can access.");
        }
    }

    /** Principals other than {@code user} that an ALLOW entry grants any access to. */
    static List<UserPrincipal> otherPrincipalsWithAccess(List<AclEntry> acl, UserPrincipal user) {
        return acl.stream()
                .filter(e -> e.type() == AclEntryType.ALLOW)
                .map(AclEntry::principal)
                .filter(p -> !p.equals(user))
                .distinct()
                .toList();
    }

    private static boolean posix() {
        return FileSystems.getDefault().supportedFileAttributeViews().contains("posix");
    }
}
