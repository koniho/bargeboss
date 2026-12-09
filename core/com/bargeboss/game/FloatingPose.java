package com.bargeboss.game;

/** Fixed-step water pose, in the same units and rotation order as rigid geometry. */
final class FloatingPose {
    final float halfLength,halfWidth;
    float heave,pitch,roll;
    FloatingPose(float length,float width){halfLength=length;halfWidth=width;}
    void sample(Game g,float x,float y,float yaw,Body ignore){
        float c=(float)StrictMath.cos(yaw),s=(float)StrictMath.sin(yaw);
        float fore=g.water.height(g,x+c*halfLength,y+s*halfLength,g.visualTicks,ignore);
        float aft=g.water.height(g,x-c*halfLength,y-s*halfLength,g.visualTicks,ignore);
        float port=g.water.height(g,x-s*halfWidth,y+c*halfWidth,g.visualTicks,ignore);
        float starboard=g.water.height(g,x+s*halfWidth,y-c*halfWidth,g.visualTicks,ignore);
        heave=(fore+aft+port+starboard)*.25f;
        pitch=-(float)StrictMath.atan2(fore-aft,2*halfLength*ArticulatedModel.Z_SCALE);
        roll=(float)StrictMath.atan2(port-starboard,2*halfWidth*ArticulatedModel.Z_SCALE);
    }
    float localX(float x,float y,float z){return (float)(StrictMath.cos(pitch)*x+StrictMath.sin(pitch)*StrictMath.sin(roll)*y+StrictMath.sin(pitch)*StrictMath.cos(roll)*z);}
    float localY(float x,float y,float z){return (float)(StrictMath.cos(roll)*y-StrictMath.sin(roll)*z);}
    float rise(float x,float y,float z){return heave+(float)(-StrictMath.sin(pitch)*x+StrictMath.cos(pitch)*StrictMath.sin(roll)*y+StrictMath.cos(pitch)*StrictMath.cos(roll)*z)*ArticulatedModel.Z_SCALE;}
}
