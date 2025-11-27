import java.io.*;
import java.util.*;

public class SimpleSecureFileManager {

    static Scanner sobj = new Scanner(System.in);

    public static void main(String[] args) {
        while (true) {
            System.out.println("\n=====================================");
            System.out.println("   File Packer Unpacker");
            System.out.println("=====================================");
            System.out.println("1. List files in folder");
            System.out.println("2. Copy file");
            System.out.println("3. Pack & encrypt folder into single file");
            System.out.println("4. Preview packed file contents");
            System.out.println("5. Unpack & decrypt packed file");
            System.out.println("6. Exit");
            System.out.print("Enter your choice : ");

            int choice;
            try {
                choice = Integer.parseInt(sobj.nextLine());
            } catch (Exception e) {
                System.out.println("Invalid input, try again.");
                continue;
            }

            try {
                switch (choice) {
                    case 1:
                        listFilesInFolder();
                        break;
                    case 2:
                        copyFile();
                        break;
                    case 3:
                        packAndEncryptFolder();
                        break;
                    case 4:
                        previewPackedFile();
                        break;
                    case 5:
                        unpackAndDecryptFile();
                        break;
                    case 6:
                        System.out.println("Exiting... Goodbye!");
                        return;
                    default:
                        System.out.println("Invalid choice, try again.");
                }
            } catch (Exception e) {
                System.out.println("Error : " + e.getMessage());
            }
        }
    }

    public static void listFilesInFolder() {
        System.out.print("Enter folder path : ");
        String folderName = sobj.nextLine();

        File fobj = new File(folderName);

        if (fobj.exists() && fobj.isDirectory()) {
            File[] allfiles = fobj.listFiles();

            if (allfiles == null || allfiles.length == 0) {
                System.out.println("Folder is empty.");
                return;
            }

            System.out.println("Number of entries : " + allfiles.length);
            System.out.println("Name\t\tSize (bytes)");
            System.out.println("-------------------------------------");
            for (File file : allfiles) {
                System.out.println(file.getName() + "\t\t" + file.length());
            }
        } else {
            System.out.println("There is no such folder or it is not a directory.");
        }
    }

    public static void copyFile() throws IOException {
        System.out.print("Enter source file name : ");
        String source = sobj.nextLine();

        System.out.print("Enter destination file name : ");
        String dest = sobj.nextLine();

        File fsource = new File(source);
        File fdest = new File(dest);

        if (!fsource.exists() || !fsource.isFile()) {
            System.out.println("Source file does not exist.");
            return;
        }

        if (!fdest.exists()) {
            if (!fdest.createNewFile()) {
                System.out.println("Unable to create destination file.");
                return;
            }
        }

        FileInputStream fiobj = null;
        FileOutputStream foobj = null;

        try {
            fiobj = new FileInputStream(fsource);
            foobj = new FileOutputStream(fdest);

            byte[] buffer = new byte[1024];
            int ret;
            while ((ret = fiobj.read(buffer)) != -1) {
                foobj.write(buffer, 0, ret);
            }
            System.out.println("File copied successfully.");
        } finally {
            if (fiobj != null) fiobj.close();
            if (foobj != null) foobj.close();
        }
    }


    // XOR-based simple encryption/decryption
    public static void applyXOR(byte[] buffer, int length, int key) {
        for (int i = 0; i < length; i++) {
            buffer[i] = (byte)(buffer[i] ^ key);
        }
    }

   
    public static void packAndEncryptFolder() throws Exception {
        System.out.print("Enter folder path to pack : ");
        String folderName = sobj.nextLine();

        File folder = new File(folderName);
        if (!folder.exists() || !folder.isDirectory()) {
            System.out.println("Invalid folder.");
            return;
        }

        System.out.print("Enter packed file name to create : ");
        String packFileName = sobj.nextLine();

        File packFile = new File(packFileName);
        if (!packFile.exists()) {
            if (!packFile.createNewFile()) {
                System.out.println("Unable to create packed file.");
                return;
            }
        }

        System.out.print("Enter numeric key for encryption (1-255) : ");
        int key = Integer.parseInt(sobj.nextLine());

        File[] allfiles = folder.listFiles();
        if (allfiles == null || allfiles.length == 0) {
            System.out.println("Folder is empty. Nothing to pack.");
            return;
        }

        FileOutputStream fos = null;
        DataOutputStream dos = null;

        try {
            fos = new FileOutputStream(packFile);
            dos = new DataOutputStream(fos);

            // Write number of files
            dos.writeInt(allfiles.length);

            byte[] buffer = new byte[1024];

            for (File file : allfiles) {
                if (!file.isFile()) {
                    continue; // skip directories
                }

                String name = file.getName();
                long size = file.length();

                System.out.println("Packing file : " + name + " (" + size + " bytes)");

                // Write header: name + size (header is NOT encrypted)
                dos.writeUTF(name);
                dos.writeLong(size);

                // Write encrypted content
                FileInputStream fis = null;
                try {
                    fis = new FileInputStream(file);
                    long remaining = size;
                    while (remaining > 0) {
                        int toRead = (int)Math.min(buffer.length, remaining);
                        int read = fis.read(buffer, 0, toRead);
                        if (read == -1) {
                            break;
                        }
                        // encrypt buffer
                        applyXOR(buffer, read, key);
                        dos.write(buffer, 0, read);
                        remaining -= read;
                    }
                } finally {
                    if (fis != null) fis.close();
                }
            }

            System.out.println("Packing and simple encryption completed successfully.");
        } finally {
            if (dos != null) dos.close();
        }
    }


    public static void previewPackedFile() throws Exception {
        System.out.print("Enter packed file name : ");
        String packFileName = sobj.nextLine();

        File packFile = new File(packFileName);
        if (!packFile.exists() || !packFile.isFile()) {
            System.out.println("Packed file does not exist.");
            return;
        }

        FileInputStream fis = null;
        DataInputStream dis = null;

        try {
            fis = new FileInputStream(packFile);
            dis = new DataInputStream(fis);

            int fileCount = dis.readInt();
            System.out.println("Number of files in packed file : " + fileCount);
            System.out.println("Files:");
            System.out.println("------------------------------------");

            for (int i = 0; i < fileCount; i++) {
                String name = dis.readUTF();
                long size = dis.readLong();
                System.out.println((i + 1) + ". " + name + " (" + size + " bytes)");

                // Skip encrypted file data
                long remaining = size;
                byte[] buffer = new byte[1024];
                while (remaining > 0) {
                    int toRead = (int)Math.min(buffer.length, remaining);
                    int read = dis.read(buffer, 0, toRead);
                    if (read == -1) {
                        throw new EOFException("Unexpected end of packed file while skipping data.");
                    }
                    remaining -= read;
                }
            }

        } finally {
            if (dis != null) dis.close();
        }
    }


    public static void unpackAndDecryptFile() throws Exception {
        System.out.print("Enter packed file name : ");
        String packFileName = sobj.nextLine();

        File packFile = new File(packFileName);
        if (!packFile.exists() || !packFile.isFile()) {
            System.out.println("Packed file does not exist.");
            return;
        }

        System.out.print("Enter destination folder path to restore files : ");
        String destFolderName = sobj.nextLine();

        File destFolder = new File(destFolderName);
        if (!destFolder.exists()) {
            if (!destFolder.mkdirs()) {
                System.out.println("Unable to create destination folder.");
                return;
            }
        }

        System.out.print("Enter numeric key used for encryption (1-255) : ");
        int key = Integer.parseInt(sobj.nextLine());

        FileInputStream fis = null;
        DataInputStream dis = null;

        try {
            fis = new FileInputStream(packFile);
            dis = new DataInputStream(fis);

            int fileCount = dis.readInt();
            System.out.println("Number of files to unpack : " + fileCount);

            byte[] buffer = new byte[1024];

            for (int i = 0; i < fileCount; i++) {
                String name = dis.readUTF();
                long size = dis.readLong();

                System.out.println("Unpacking file : " + name + " (" + size + " bytes)");

                File outFile = new File(destFolder, name);
                FileOutputStream fos = null;

                try {
                    fos = new FileOutputStream(outFile);
                    long remaining = size;

                    while (remaining > 0) {
                        int toRead = (int)Math.min(buffer.length, remaining);
                        int read = dis.read(buffer, 0, toRead);
                        if (read == -1) {
                            throw new EOFException("Unexpected end of packed file during unpack.");
                        }
                        // decrypt buffer
                        applyXOR(buffer, read, key);
                        fos.write(buffer, 0, read);
                        remaining -= read;
                    }
                } finally {
                    if (fos != null) fos.close();
                }
            }

            System.out.println("Unpacking and decryption completed successfully.");
        } finally {
            if (dis != null) dis.close();
        }
    }
}
