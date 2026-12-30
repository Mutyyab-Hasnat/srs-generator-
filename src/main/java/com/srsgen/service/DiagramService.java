package com.srsgen.service;

import com.srsgen.model.Srs;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.sourceforge.plantuml.FileFormat;
import net.sourceforge.plantuml.FileFormatOption;
import net.sourceforge.plantuml.SourceStringReader;

/** Turns the AI's JSON model into PlantUML text (so the syntax is always valid) and renders PNG bytes. */
public final class DiagramService {
    private static final String HEAD = "@startuml\n!pragma layout smetana\nskinparam shadowing false\n"
            + "skinparam dpi 120\nskinparam defaultFontName SansSerif\nskinparam backgroundColor white\n";

    private DiagramService() { }

    public static byte[] useCaseDiagram(Srs s) throws IOException {
        Map<String, String> ids = new LinkedHashMap<>();
        for (Srs.Actor a : s.actors) ids.putIfAbsent(a.name, "A" + (ids.size() + 1));
        for (Srs.UseCase u : s.useCases) ids.putIfAbsent(u.actor, "A" + (ids.size() + 1));
        StringBuilder b = new StringBuilder(HEAD).append("left to right direction\n");
        ids.forEach((name, id) -> b.append("actor \"").append(q(name)).append("\" as ").append(id).append('\n'));
        b.append("rectangle \"").append(q(s.title)).append("\" {\n");
        int n = 0;
        for (Srs.UseCase u : s.useCases) b.append("  usecase \"").append(q(u.name)).append("\" as U").append(++n).append('\n');
        b.append("}\n");
        n = 0;
        for (Srs.UseCase u : s.useCases) b.append(ids.get(u.actor)).append(" --> U").append(++n).append('\n');
        return render(b.append("@enduml\n").toString());
    }

    public static byte[] classDiagram(Srs s) throws IOException {
        Set<String> names = new LinkedHashSet<>();
        for (Srs.ClassDef c : s.classes) names.add(id(c.name));
        StringBuilder b = new StringBuilder(HEAD).append("skinparam classAttributeIconSize 0\n");
        for (Srs.ClassDef c : s.classes) {
            b.append("class ").append(id(c.name)).append(" {\n");
            for (String a : c.attributes) b.append("  ").append(member(a)).append('\n');
            for (String m : c.methods) b.append("  ").append(member(m)).append('\n');
            b.append("}\n");
        }
        for (Srs.ClassDef c : s.classes) {
            for (Srs.Relation r : c.relations) {
                String to = id(r.to);
                if (!names.contains(to)) continue;
                b.append(id(c.name)).append(' ').append(arrow(r.type)).append(' ').append(to);
                if (r.label != null && !r.label.isBlank()) b.append(" : ").append(q(r.label));
                b.append('\n');
            }
        }
        return render(b.append("@enduml\n").toString());
    }

    private static String arrow(String type) {
        String t = type == null ? "" : type.toLowerCase();
        if (t.startsWith("inherit")) return "--|>";
        if (t.startsWith("compos")) return "*--";
        if (t.startsWith("aggreg")) return "o--";
        if (t.startsWith("depend")) return "..>";
        return "-->";
    }

    private static String id(String name) {
        String s = name == null ? "" : name.replaceAll("[^A-Za-z0-9_]", "");
        return s.isEmpty() ? "Unnamed" : s;
    }

    private static String member(String m) {
        return m == null ? "" : m.replace("{", "(").replace("}", ")").replaceAll("[\\r\\n]+", " ");
    }

    private static String q(String s) {
        return s == null ? "" : s.replace('"', '\'').replaceAll("[\\r\\n]+", " ");
    }

    private static byte[] render(String source) throws IOException {
        ByteArrayOutputStream os = new ByteArrayOutputStream();
        new SourceStringReader(source).outputImage(os, new FileFormatOption(FileFormat.PNG));
        return os.toByteArray();
    }
}
