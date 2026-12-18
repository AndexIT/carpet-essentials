package lab.bots;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Bounded decoding for the Carpet Extra v2 placement protocol. */
public record PlacementHint(int value, BlockHitResult normalized) {
    public static final ThreadLocal<PlacementHint> CURRENT = new ThreadLocal<>();

    public static PlacementHint decode(BlockHitResult hit) {
        BlockPos clicked=hit.getBlockPos();
        Vec3 point=hit.getLocation();
        double x=point.x-clicked.getX();
        double y=point.y-clicked.getY();
        double z=point.z-clicked.getZ();
        // v2 uses an even X offset and reserves the fractional position for the hit.
        if(hit.isWorldBorderHit() || !(x>=2 && x<=161 && y>=0 && y<=1 && z>=0 && z<=1)) return null;
        int value=(int)((x-2)/2);
        double originalX=x-2-2*value;
        if(originalX>1 || (value&15)>6) return null;
        Vec3 normalized=new Vec3(clicked.getX()+originalX,point.y,point.z);
        return new PlacementHint(value,new BlockHitResult(normalized,hit.getDirection(),clicked,hit.isInside()));
    }
}
