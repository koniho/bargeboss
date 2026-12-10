// Arcade hemp: deep strand grooves, a hot specular stripe and a dark outline that lifts the line off the water.
// Continuous along-rope coordinates keep braiding registered across depth-sorted spans.
// RopeMaterial.shade is the exact Java reference; keep both in step.
float4 ropeShade(float2 uv) {
    float across=uv.y*2.0-1.0;
    float twist=uv.x*6.2831853+across*3.3;
    float strand=0.5+0.5*cos(twist);
    float groove=smoothstep(0.0,0.35,strand);
    float roundness=sqrt(max(0.0,1.0-across*across));
    float s=(across+0.38)*4.5;
    float spec=exp(-s*s)*(0.55+0.45*strand);
    float light=0.3+0.62*roundness*groove+0.1*strand+0.75*spec;
    float outline=smoothstep(0.66,0.84,abs(across));
    float edge=1.0-smoothstep(0.9,1.0,abs(across));
    return float4(float3(light*(1.0-0.8*outline)),1.0)*edge;
}
