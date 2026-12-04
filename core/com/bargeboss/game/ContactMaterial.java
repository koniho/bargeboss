package com.bargeboss.game;

/** Physical contact surfaces, independent of decorative render materials. */
public enum ContactMaterial {
    METAL, FIBERGLASS, RUBBER, SHORE;
    static ContactMaterial of(Watercraft craft){
        if(craft instanceof Body)return VehicleCatalog.contactMaterial((Body)craft);
        if(craft instanceof Buoys.Buoy)return ((Buoys.Buoy)craft).yielding?RUBBER:METAL;
        return SHORE;
    }
}
