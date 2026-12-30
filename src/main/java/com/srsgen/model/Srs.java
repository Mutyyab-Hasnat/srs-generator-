package com.srsgen.model;

import java.util.ArrayList;
import java.util.List;

/** The whole SRS. Field names match the JSON the AI is asked to return (Gson maps them directly). */
public class Srs {
    public String title = "", purpose = "", vision = "";
    public List<String> inScope = new ArrayList<>();
    public List<String> outOfScope = new ArrayList<>();
    public List<String> assumptions = new ArrayList<>();
    public List<String> constraints = new ArrayList<>();
    public List<Actor> actors = new ArrayList<>();
    public List<Term> definitions = new ArrayList<>();
    public List<Requirement> functional = new ArrayList<>();
    public List<Requirement> nonFunctional = new ArrayList<>();
    public List<UseCase> useCases = new ArrayList<>();
    public List<ClassDef> classes = new ArrayList<>();
    public transient byte[] useCaseDiagram, classDiagram;

    public static class Actor { public String name = "", role = ""; }
    public static class Term { public String term = "", meaning = ""; }
    public static class Requirement { public String id = "", category = "", title = "", description = "", priority = "Medium"; }
    public static class UseCase { public String id = "", name = "", actor = "", description = ""; }
    public static class ClassDef {
        public String name = "";
        public List<String> attributes = new ArrayList<>();
        public List<String> methods = new ArrayList<>();
        public List<Relation> relations = new ArrayList<>();
    }
    public static class Relation { public String to = "", type = "association", label = ""; }
}
