package com.imcraft.profesiones.client.mochila;

import net.minecraft.client.model.HumanoidModel;

/** Pose de los brazos al cargar un bulto: los dos al frente, abrazándolo (5.13.3). */
public final class BultoPose {

    private static HumanoidModel.ArmPose pose;

    public static HumanoidModel.ArmPose pose() {
        if (pose == null) pose = HumanoidModel.ArmPose.create("IMCRAFTPROF_BULTO", true, (model, entity, arm) -> {
            model.rightArm.xRot = -0.95F;
            model.leftArm.xRot = -0.95F;
            model.rightArm.yRot = -0.35F;
            model.leftArm.yRot = 0.35F;
        });
        return pose;
    }

    private BultoPose() {}
}
