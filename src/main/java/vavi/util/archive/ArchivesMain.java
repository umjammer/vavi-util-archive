/*
 * Copyright (c) 2022 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.util.archive;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;

import org.apache.tika.Tika;


/**
 * ArchivesMain.
 * <p>
 * Lists the entries of an archive.
 * <pre>
 * ArchivesMain [--html|--json] archive
 * </pre>
 * <ul>
 * <li>{@code --html} (default) an html table</li>
 * <li>{@code --json} a json object for programs (e.g. a quick look extension)
 * <pre>
 * {"name": "foo.lzh", "entries": [
 *   {"name": "dir/a.txt", "directory": false, "size": 123, "compressedSize": 100, "time": 1636130220000},
 *   ...
 * ]}
 * </pre>
 * </li>
 * </ul>
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2022-11-29 nsano initial version <br>
 */
public class ArchivesMain {

    /**
     * @param args [--html|--json] archive file
     */
    public static void main(String[] args) throws Exception {
        String format = "html";
        String file = null;
        for (String arg : args) {
            switch (arg) {
            case "--html" -> format = "html";
            case "--json" -> format = "json";
            default -> file = arg;
            }
        }
        if (file == null) {
            System.err.println("usage: ArchivesMain [--html|--json] archive");
            System.exit(1);
        }

        Path path = Paths.get(file);
        Archive archive = Archives.getArchive(path.toFile());
        try {
            System.out.println("json".equals(format) ? toJson(archive, path) : toHtml(archive));
        } finally {
            archive.close();
        }
    }

    /** json for programs */
    static String toJson(Archive archive, Path path) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"name\":").append(jsonString(path.getFileName().toString()));
        sb.append(",\"entries\":[");
        Entry[] entries = archive.entries();
        for (int i = 0; i < entries.length; i++) {
            Entry entry = entries[i];
            if (i > 0) sb.append(",");
            sb.append("\n{\"name\":").append(jsonString(entry.getName()));
            sb.append(",\"directory\":").append(entry.isDirectory());
            sb.append(",\"size\":").append(entry.getSize());
            sb.append(",\"compressedSize\":").append(entry.getCompressedSize());
            sb.append(",\"time\":").append(entry.getTime());
            sb.append("}");
        }
        sb.append("\n]}");
        return sb.toString();
    }

    /** escapes a string as a json string literal */
    static String jsonString(String s) {
        if (s == null) return "null";
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
            case '"' -> sb.append("\\\"");
            case '\\' -> sb.append("\\\\");
            case '\n' -> sb.append("\\n");
            case '\r' -> sb.append("\\r");
            case '\t' -> sb.append("\\t");
            default -> {
                if (c < 0x20) {
                    sb.append(String.format("\\u%04x", (int) c));
                } else {
                    sb.append(c);
                }
            }
            }
        }
        return sb.append('"').toString();
    }

    /** html table for humans */
    static String toHtml(Archive archive) throws IOException {
        Tika tika = new Tika();
        StringBuilder sb = new StringBuilder();
        sb.append("<table>\n");
        sb.append("<tr><th>name</th><th>lastModified</th><th>size</th><th>type</th></tr>\n");
        for (Entry entry : archive.entries()) {
            sb.append(toHtml(tika, archive, entry));
            sb.append("\n");
        }
        sb.append("</table>");
        return sb.toString();
    }

    static String toHtml(Tika tika, Archive archive, Entry entry) throws IOException {
        return "<tr>" +
                "<td>" + htmlEscape(entry.getName()) + "</td>" +
                "<td>" + Instant.ofEpochMilli(entry.getTime()) + "</td>" +
                "<td>" + entry.getSize() + "</td>" +
                "<td>" + (entry.isDirectory() ? "directory" : tika.detect(archive.getInputStream(entry))) + "</td>" +
                "</tr>";
    }

    static String htmlEscape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
