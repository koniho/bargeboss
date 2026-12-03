package com.bargeboss.game;
/** Every rail vertex, including tube thickness, must remain over its supporting deck. */
public final class WatercraftRailCheck {
    public static void main(String[] args){int lower=0,upper=0;WatercraftMesh m=WatercraftModels.detailedTug();
        for(WatercraftMesh.Face f:m.faces)for(double[] p:f.xyz){
            if(f.color==0xb4b8aa||f.color==0xc4c6b7){
                double x=p[0]/.945,y=p[1]/(.945*20.5),cap=Math.max(0,Math.abs(x)-29)/21;
                if(cap*cap+y*y>1+1e-9)throw new AssertionError("Lower rail beyond deck at "+p[0]+","+p[1]);lower++;
            }
            if(f.color==0xd1d0bd){double x=Math.abs(p[0]-WatercraftModels.TUG_CABIN_FORWARD),y=Math.abs(p[1]);
                if(x>27||y>15||x+y>39.8)throw new AssertionError("Upper rail beyond beveled platform");upper++;
            }
        }
        if(lower==0||upper==0)throw new AssertionError("Missing rail geometry");
        System.out.println(lower+" lower / "+upper+" upper rail vertices stay over supporting decks");
    }
}
