package studio.modroll.critfall.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.modroll.critfall.combat.DamageMemory;
import studio.modroll.critfall.combat.FarAttacks;
import studio.modroll.critfall.combat.HurtFeedback;
import studio.modroll.critfall.data.EntityProfileHolder;
import studio.modroll.critfall.data.ProfileLookup;
import studio.modroll.critfall.fabric.CritfallHurtState;

/**
 * Fabric damage interception. The roll itself runs in {@code ServerLivingEntityEvents.ALLOW_DAMAGE}
 * ({@link studio.modroll.critfall.fabric.FabricDamageHook}) — the one point that matches NeoForge's
 * {@code LivingIncomingDamageEvent}: after the invulnerability/i-frame checks, before mitigation, and
 * before {@code actuallyHurt}. That event owns MISS/FUMBLE cancellation (no mixin needed for it).
 *
 * <p>This mixin only does what no Fabric event can: replace the outgoing amount with the rolled
 * damage and suppress base-armor reduction. It reads the decision the hook cached on this entity via
 * {@link CritfallHurtState}. Because the hook runs strictly before {@code actuallyHurt}, the fields
 * are always set before these injectors read them — no injector-ordering ambiguity.
 *
 * <p>It also wraps the whole {@code hurt} for {@link HurtFeedback}, so a rolled hit's feedback is
 * sent once the hurt has fully resolved (mitigation, totem, death). A wrap rather than a RETURN
 * inject: it still runs when another mod's ALLOW_DAMAGE listener cancels the hurt early.
 *
 * <p>It also holds and saves the entity profile assigned to the entity ({@link EntityProfileHolder}), and lets a
 * rolled miss set the last damage source ({@link DamageMemory}). It tells {@link FarAttacks} when a mob learns its
 * attacker.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements CritfallHurtState, DamageMemory, EntityProfileHolder {

    @Unique
    private ResourceLocation critfall$profileId;

    @Shadow
    private DamageSource lastDamageSource;

    @Shadow
    private long lastDamageStamp;

    @Override
    public void critfall$rememberDamage(DamageSource source) {
        LivingEntity self = (LivingEntity) (Object) this;
        this.lastDamageSource = source;
        this.lastDamageStamp = self.level().getGameTime();
    }

    @Override
    public ResourceLocation critfall$profileId() {
        return critfall$profileId;
    }

    @Override
    public void critfall$setProfileId(ResourceLocation id) {
        this.critfall$profileId = id;
    }

    /** Saves an assigned entity profile with the entity. */
    @Inject(method = "addAdditionalSaveData", at = @At("HEAD"))
    private void critfall$saveProfile(CompoundTag tag, CallbackInfo ci) {
        ProfileLookup.saveAssignedProfile(this, tag);
    }

    /** Loads it back, also from {@code /summon} and {@code /data merge}. */
    @Inject(method = "readAdditionalSaveData", at = @At("HEAD"))
    private void critfall$loadProfile(CompoundTag tag, CallbackInfo ci) {
        ProfileLookup.loadAssignedProfile(this, tag);
    }

    @Inject(method = "setLastHurtByMob", at = @At("RETURN"))
    private void critfall$noteFarAttack(LivingEntity attacker, CallbackInfo ci) {
        FarAttacks.attacked((LivingEntity) (Object) this, attacker);
    }

    @Unique
    private boolean critfall$active;

    @Unique
    private float critfall$amount;

    @Unique
    private boolean critfall$bypassArmor;

    @Override
    public void critfall$store(float amount, boolean bypassArmor) {
        this.critfall$active = true;
        this.critfall$amount = amount;
        this.critfall$bypassArmor = bypassArmor;
    }

    @Override
    public void critfall$clear() {
        this.critfall$active = false;
        this.critfall$amount = 0.0f;
        this.critfall$bypassArmor = false;
    }

    @Override
    public boolean critfall$active() {
        return critfall$active;
    }

    @Override
    public float critfall$amount() {
        return critfall$amount;
    }

    @Override
    public boolean critfall$bypassArmor() {
        return critfall$bypassArmor;
    }

    /** Substitute the rolled damage for the vanilla amount on a HIT/CRIT (runs after the hook). */
    @ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), argsOnly = true)
    private float critfall$replaceAmount(float amount) {
        return critfall$active ? critfall$amount : amount;
    }

    /** Fabric equivalent of NeoForge addReductionModifier(ARMOR, ->0): skip base armor when asked. */
    @Inject(method = "getDamageAfterArmorAbsorb", at = @At("HEAD"), cancellable = true)
    private void critfall$bypassArmor(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        if (critfall$active && critfall$bypassArmor) {
            cir.setReturnValue(amount);
        }
    }

    @WrapMethod(method = "hurt")
    private boolean critfall$resolveFeedback(DamageSource source, float amount, Operation<Boolean> original) {
        LivingEntity self = (LivingEntity) (Object) this;
        HurtFeedback.enter(self);
        boolean completed = false;
        try {
            boolean hurt = original.call(source, amount);
            completed = true;
            return hurt;
        } finally {
            HurtFeedback.exit(self, completed);
        }
    }

    /** A totem kept this entity alive: the hurt was lethal, so it must never read as negated. */
    @Inject(method = "checkTotemDeathProtection", at = @At("RETURN"))
    private void critfall$noteDeathProtection(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            HurtFeedback.deathProtectionUsed((LivingEntity) (Object) this);
        }
    }
}
