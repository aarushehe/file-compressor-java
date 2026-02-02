import java.io.*;
import java.util.*;

public class FileCompressor {
    
    // ============== HUFFMAN IMPLEMENTATION ==============
    
    static class HuffmanNode implements Comparable<HuffmanNode> {
        int freq;
        byte data;
        HuffmanNode left, right;
        
        HuffmanNode(byte data, int freq) {
            this.data = data;
            this.freq = freq;
        }
        
        HuffmanNode(HuffmanNode left, HuffmanNode right) {
            this.left = left;
            this.right = right;
            this.freq = left.freq + right.freq;
        }
        
        boolean isLeaf() {
            return left == null && right == null;
        }
        
        public int compareTo(HuffmanNode other) {
            return this.freq - other.freq;
        }
    }
    
    static class BitOutputStream {
        private OutputStream out;
        private int buffer;
        private int bitCount;
        
        BitOutputStream(OutputStream out) {
            this.out = out;
            buffer = 0;
            bitCount = 0;
        }
        
        void writeBit(boolean bit) throws IOException {
            buffer = (buffer << 1) | (bit ? 1 : 0);
            bitCount++;
            if (bitCount == 8) {
                out.write(buffer);
                buffer = 0;
                bitCount = 0;
            }
        }
        
        void writeByte(byte b) throws IOException {
            for (int i = 7; i >= 0; i--) {
                writeBit(((b >> i) & 1) == 1);
            }
        }
        
        void writeInt(int value) throws IOException {
            for (int i = 31; i >= 0; i--) {
                writeBit(((value >> i) & 1) == 1);
            }
        }
        
        void close() throws IOException {
            while (bitCount != 0) writeBit(false);
            out.close();
        }
    }
    
    static class BitInputStream {
        private InputStream in;
        private int buffer;
        private int bitCount;
        
        BitInputStream(InputStream in) {
            this.in = in;
            buffer = 0;
            bitCount = 0;
        }
        
        boolean readBit() throws IOException {
            if (bitCount == 0) {
                buffer = in.read();
                if (buffer == -1) return false;
                bitCount = 8;
            }
            return ((buffer >> --bitCount) & 1) == 1;
        }
        
        byte readByte() throws IOException {
            byte b = 0;
            for (int i = 0; i < 8; i++) {
                b = (byte)((b << 1) | (readBit() ? 1 : 0));
            }
            return b;
        }
        
        int readInt() throws IOException {
            int value = 0;
            for (int i = 0; i < 32; i++) {
                value = (value << 1) | (readBit() ? 1 : 0);
            }
            return value;
        }
        
        void close() throws IOException {
            in.close();
        }
    }
    
    // ============== COMPRESSION LOGIC ==============
    
    public static void compress(String inputFile, String outputFile) throws IOException {
        System.out.println("📦 Reading file: " + inputFile);
        
        // Read entire file
        FileInputStream fis = new FileInputStream(inputFile);
        byte[] data = new byte[fis.available()];
        fis.read(data);
        fis.close();
        
        System.out.println("📊 Building frequency table...");
        // Build frequency table
        Map<Byte, Integer> freq = new HashMap<>();
        for (byte b : data) {
            freq.put(b, freq.getOrDefault(b, 0) + 1);
        }
        
        // Build priority queue
        PriorityQueue<HuffmanNode> pq = new PriorityQueue<>();
        for (Map.Entry<Byte, Integer> entry : freq.entrySet()) {
            pq.add(new HuffmanNode(entry.getKey(), entry.getValue()));
        }
        
        // Build Huffman tree
        while (pq.size() > 1) {
            HuffmanNode left = pq.poll();
            HuffmanNode right = pq.poll();
            pq.add(new HuffmanNode(left, right));
        }
        
        HuffmanNode root = pq.poll();
        
        // Generate codes
        Map<Byte, String> codes = new HashMap<>();
        generateCodes(root, "", codes);
        
        System.out.println("💾 Writing compressed file...");
        // Write compressed file
        BitOutputStream bos = new BitOutputStream(new FileOutputStream(outputFile));
        
        // Write header: number of unique bytes
        bos.writeInt(freq.size());
        
        // Write each byte and its frequency
        for (Map.Entry<Byte, Integer> entry : freq.entrySet()) {
            bos.writeByte(entry.getKey());
            bos.writeInt(entry.getValue());
        }
        
        // Write total number of bits
        int totalBits = 0;
        for (byte b : data) {
            totalBits += codes.get(b).length();
        }
        bos.writeInt(totalBits);
        
        // Write encoded data
        for (byte b : data) {
            String code = codes.get(b);
            for (char c : code.toCharArray()) {
                bos.writeBit(c == '1');
            }
        }
        
        bos.close();
        
        System.out.println("✅ Compression complete!");
    }
    
    public static void decompress(String inputFile, String outputFile) throws IOException {
        System.out.println("📤 Reading compressed file: " + inputFile);
        
        BitInputStream bis = new BitInputStream(new FileInputStream(inputFile));
        
        // Read header
        int uniqueBytes = bis.readInt();
        Map<Byte, Integer> freq = new HashMap<>();
        
        for (int i = 0; i < uniqueBytes; i++) {
            byte b = bis.readByte();
            int f = bis.readInt();
            freq.put(b, f);
        }
        
        // Rebuild Huffman tree
        PriorityQueue<HuffmanNode> pq = new PriorityQueue<>();
        for (Map.Entry<Byte, Integer> entry : freq.entrySet()) {
            pq.add(new HuffmanNode(entry.getKey(), entry.getValue()));
        }
        
        while (pq.size() > 1) {
            HuffmanNode left = pq.poll();
            HuffmanNode right = pq.poll();
            pq.add(new HuffmanNode(left, right));
        }
        
        HuffmanNode root = pq.poll();
        
        // Read total bits
        int totalBits = bis.readInt();
        
        // Decode data
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        HuffmanNode current = root;
        
        for (int i = 0; i < totalBits; i++) {
            boolean bit = bis.readBit();
            current = bit ? current.right : current.left;
            
            if (current.isLeaf()) {
                baos.write(current.data);
                current = root;
            }
        }
        
        bis.close();
        
        // Write decompressed file
        FileOutputStream fos = new FileOutputStream(outputFile);
        fos.write(baos.toByteArray());
        fos.close();
        
        System.out.println("✅ Decompression complete!");
    }
    
    private static void generateCodes(HuffmanNode node, String code, Map<Byte, String> codes) {
        if (node.isLeaf()) {
            codes.put(node.data, code.isEmpty() ? "0" : code);
        } else {
            generateCodes(node.left, code + "0", codes);
            generateCodes(node.right, code + "1", codes);
        }
    }
    
    // ============== USER INTERFACE ==============
    
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        
        System.out.println("╔════════════════════════════════╗");
        System.out.println("║     FILE COMPRESSOR v2.0       ║");
        System.out.println("║     (Foolproof Version)        ║");
        System.out.println("╚════════════════════════════════╝");
        
        while (true) {
            System.out.println("\n===== MAIN MENU =====");
            System.out.println("1. Compress File");
            System.out.println("2. Decompress File");
            System.out.println("3. Quick Test");
            System.out.println("4. Exit");
            System.out.print("\nChoice: ");
            
            String choice = scanner.nextLine();
            
            try {
                switch (choice) {
                    case "1":
                        System.out.print("Input file to compress: ");
                        String input = scanner.nextLine();
                        System.out.print("Output file (.huff): ");
                        String output = scanner.nextLine();
                        
                        if (output.isEmpty()) output = input + ".huff";
                        
                        long startTime = System.currentTimeMillis();
                        compress(input, output);
                        long endTime = System.currentTimeMillis();
                        
                        // Show results
                        File inFile = new File(input);
                        File outFile = new File(output);
                        
                        if (inFile.exists() && outFile.exists()) {
                            long originalSize = inFile.length();
                            long compressedSize = outFile.length();
                            double ratio = 100.0 - (compressedSize * 100.0 / originalSize);
                            
                            System.out.println("\n📊 RESULTS:");
                            System.out.println("Original size:  " + originalSize + " bytes");
                            System.out.println("Compressed size: " + compressedSize + " bytes");
                            System.out.printf("Compression ratio: %.2f%%\n", ratio);
                            System.out.println("Time: " + (endTime - startTime) + " ms");
                        }
                        break;
                        
                    case "2":
                        System.out.print("Input file (.huff): ");
                        input = scanner.nextLine();
                        System.out.print("Output file: ");
                        output = scanner.nextLine();
                        
                        if (output.isEmpty()) output = input.replace(".huff", "_decompressed");
                        
                        startTime = System.currentTimeMillis();
                        decompress(input, output);
                        endTime = System.currentTimeMillis();
                        
                        System.out.println("Time: " + (endTime - startTime) + " ms");
                        break;
                        
                    case "3":
                        quickTest();
                        break;
                        
                    case "4":
                        System.out.println("Goodbye!");
                        scanner.close();
                        return;
                        
                    default:
                        System.out.println("Invalid choice!");
                }
            } catch (Exception e) {
                System.out.println("❌ ERROR: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
    
    private static void quickTest() {
        System.out.println("\n⚡ Running quick test...");
        
        try {
            // Create a test file
            String testFile = "test_sample.txt";
            FileWriter writer = new FileWriter(testFile);
            
            // Write repetitive text (compresses well)
            writer.write("AAAABBCD");
            writer.write("\nHuffman coding is awesome!\n");
            writer.write("AAAABBCD".repeat(10));
            writer.close();
            
            System.out.println("Created test file: " + testFile);
            
            // Compress it
            String compressed = "test_compressed.huff";
            compress(testFile, compressed);
            
            // Decompress it
            String decompressed = "test_decompressed.txt";
            decompress(compressed, decompressed);
            
            // Compare files
            File original = new File(testFile);
            File decomp = new File(decompressed);
            
            if (original.length() == decomp.length()) {
                System.out.println("✅ TEST PASSED! Files match in size.");
            } else {
                System.out.println("❌ TEST FAILED! Files don't match.");
            }
            
            // Show file sizes
            System.out.println("\nOriginal: " + original.length() + " bytes");
            System.out.println("Compressed: " + new File(compressed).length() + " bytes");
            System.out.println("Decompressed: " + decomp.length() + " bytes");
            
            // Cleanup (optional)
            // new File(testFile).delete();
            // new File(compressed).delete();
            // new File(decompressed).delete();
            
        } catch (Exception e) {
            System.out.println("Test failed: " + e.getMessage());
        }
    }
}