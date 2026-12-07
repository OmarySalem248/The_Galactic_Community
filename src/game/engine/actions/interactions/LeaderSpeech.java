/*
package game.engine.actions.interactions;

import game.engine.colonist.Colonist;
import game.engine.colonist.personality.PersonalityTraits;
import game.engine.relationships.Relationship;
import game.engine.relationships.RelationshipType;

public class LeaderSpeech extends InteractAction{
    public LeaderSpeech(){}


    @Override
    public void execute(Colonist c1, Colonist c2, Relationship rel1, Relationship rel2) {
        int effectiveness = (c1.getPersonality().getTrait(PersonalityTraits.INFLUENCE) -c2.getPersonality().getTrait(PersonalityTraits.INFLUENCE)  + rel2.getValue(RelationshipType.PLATONIC))/10;
        rel2.adjustValue(RelationshipType.ADMIRATION,effectiveness/2);
        c1.modFavourability(effectiveness);
    }
}

 */
