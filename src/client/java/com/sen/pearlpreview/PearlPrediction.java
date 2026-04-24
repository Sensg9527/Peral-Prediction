package com.sen.pearlpreview;

import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class PearlPrediction {

    public static final int MAX_STEPS = 80;
    public static final double STEP_DRAG = 0.99;
    public static final double STEP_GRAVITY = 0.03;
    public static final double INITIAL_SPEED = 1.5;
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    private static final double HAND_FORWARD_OFFSET = 0.6;
    private static final double HAND_SIDE_OFFSET = 0.32;
    private static final double HAND_DOWN_OFFSET = 0.18;

    public static Result predict(Player player) {
        List<Vec3> points = new ArrayList<>();

        Vec3 look = player.getLookAngle().normalize();
        Vec3 position = player.getEyePosition().add(getHandOffset(player, look));
        Vec3 velocity = player.getLookAngle().normalize().scale(INITIAL_SPEED);

        Vec3 impactPos = null;
        boolean hit = false;

        for (int i = 0; i < MAX_STEPS; i++) {
            points.add(position);

            Vec3 nextPosition = position.add(velocity);

            BlockHitResult hitResult = player.level().clip(new ClipContext(
                    position,
                    nextPosition,
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    player
            ));

            if (hitResult.getType() != HitResult.Type.MISS) {
                impactPos = hitResult.getLocation();
                points.add(impactPos);
                hit = true;
                break;
            }

            position = nextPosition;
            velocity = velocity.scale(STEP_DRAG);
            velocity = velocity.add(0.0, -STEP_GRAVITY, 0.0);
        }

        if (!hit && !points.isEmpty()) {
            impactPos = points.get(points.size() - 1);
        }

        return new Result(points, impactPos, hit);
    }

    private static Vec3 getHandOffset(Player player, Vec3 look) {
        boolean pearlInMainHand = player.getMainHandItem().is(Items.ENDER_PEARL);
        boolean renderFromRightHand = pearlInMainHand
                ? player.getMainArm() == HumanoidArm.RIGHT
                : player.getMainArm() != HumanoidArm.RIGHT;

        Vec3 side = look.cross(UP);
        if (side.lengthSqr() < 1.0E-6) {
            float yawRadians = (float) Math.toRadians(player.getYRot());
            Vec3 flatLook = new Vec3(-Math.sin(yawRadians), 0.0, Math.cos(yawRadians));
            side = flatLook.cross(UP);
        }

        side = side.normalize();

        double sideDirection = renderFromRightHand ? 1.0 : -1.0;
        return look.scale(HAND_FORWARD_OFFSET)
                .add(side.scale(HAND_SIDE_OFFSET * sideDirection))
                .add(0.0, -HAND_DOWN_OFFSET, 0.0);
    }

    public record Result(List<Vec3> points, Vec3 impactPos, boolean hitBlock) {
    }
}
