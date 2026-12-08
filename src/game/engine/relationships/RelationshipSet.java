package game.engine.relationships;

import game.engine.colonist.Colonist;

import java.util.*;

/**
 * Synchronized: interactions add and read relationships from the initiator's thread, possibly
 * not the owner's, and the UI reads them from the Swing thread. Views are returned as copies.
 */
public class RelationshipSet {
    private Colonist owner;
    private Map<String, Relationship> relationships;

    public RelationshipSet(Colonist owner) {
        this.owner = owner;
        this.relationships = new HashMap<>();
    }
    public synchronized Set<Map.Entry<String, Relationship>> entrySet() {
        return new HashMap<>(relationships).entrySet();
    }
    public synchronized void addRelationship(Relationship relationship) {
        relationships.put(relationship.getOtherName(), relationship);
    }

    public synchronized void removeRelationshipWith(String otherName) {
        relationships.remove(otherName);
    }
    public synchronized Map<String, Relationship> getRelationships(){
        return new HashMap<>(relationships);
    }

    public synchronized Relationship getRelationshipWith(String otherName) {
        return relationships.get(otherName);
    }

    public synchronized boolean hasRelationshipWith(String otherName) {
        return relationships.containsKey(otherName);
    }

    public synchronized List<Relationship> getAllRelationships() {
        return new ArrayList<>(relationships.values());
    }

    @Override
    public synchronized String toString() {
        StringBuilder sb = new StringBuilder("Relationships of " + owner.getName() + ":\n");
        for (Relationship r : relationships.values()) {
            sb.append(" - ").append(r).append("\n");
        }
        return sb.toString();
    }


    public synchronized void adjustRelationship(String otherName, RelationshipType type, int delta) {
        Relationship r = relationships.get(otherName);
        if (r != null) {
            r.adjustValue(type, delta);
        }
    }

    public synchronized Relationship getOrCreate(Colonist other) {
        return relationships.computeIfAbsent(other.getName(), n -> new Relationship(owner, other, "Neutral"));
    }



    public synchronized Set<String> getKeys() {
        return new HashSet<>(relationships.keySet());
    }

    public synchronized Relationship get(String otherName) {
        return relationships.get(otherName);
    }
}
