package com.bargeboss.game;

/** The Montrose story runs as one natural day: an evening breakdown, the overnight storm
 * rescues, dawn traffic, the beach day, a windy dusk, fireworks night and the blizzard.
 * Each mission owns a time of day; starting it eases the world LUT there (Game.easeLighting). */
final class MontroseDay {
    private MontroseDay(){}
    /** Play order of every chained Montrose mission. */
    static final int[] ORDER={Challenges.HAULOUT,Challenges.RAFT_RESCUE,Challenges.SWIMMER_RESCUE,Challenges.MONTROSE,
        Challenges.SANDBAR,Challenges.REGATTA,Challenges.WAKE_PATROL,Challenges.LOOSE_BOATS,
        Challenges.FIREWORKS_NIGHT,Challenges.DEEP_FREEZE};
    /** Mission after this one in the day; -1 ends the location. */
    static int next(int id){for(int i=0;i<ORDER.length-1;i++)if(ORDER[i]==id)return ORDER[i+1];return -1;}
    /** LightingProfile id (0 dawn, 1 day, 2 dusk, 3 night) for a Montrose mission. */
    static int time(int id){
        switch(id){
            case Challenges.RAFT_RESCUE:case Challenges.SWIMMER_RESCUE:
            case Challenges.FIREWORKS_NIGHT:case Challenges.DEEP_FREEZE:return LightingProfile.NIGHT.id;
            case Challenges.MONTROSE:return LightingProfile.DAWN.id;
            case Challenges.SANDBAR:case Challenges.REGATTA:case Challenges.WAKE_PATROL:case Challenges.WATER_TAXI:return LightingProfile.DAYLIGHT.id;
            default:return LightingProfile.DUSK.id;
        }
    }
}
