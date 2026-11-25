package com.imcraft.profesiones.data;

/** Métodos encadenables para definir los efectos de un rasgo o profesión. */
@SuppressWarnings("unchecked")
public abstract class Modifiable<T extends Modifiable<T>> {

    public final Stats mods = new Stats();

    public T damage(double v) { mods.attackDamage += v; return (T) this; }
    public T speed(double v) { mods.moveSpeed += v; return (T) this; }
    public T health(double v) { mods.maxHealth += v; return (T) this; }
    public T attackSpeed(double v) { mods.attackSpeed += v; return (T) this; }
    public T luck(double v) { mods.luck += v; return (T) this; }
    public T knockback(double v) { mods.knockback += v; return (T) this; }
    public T damageTaken(double v) { mods.damageTaken += v; return (T) this; }
    public T healing(double v) { mods.healing += v; return (T) this; }
    public T fall(double v) { mods.fallDamage += v; return (T) this; }
    public T hunger(double v) { mods.hunger += v; return (T) this; }
    public T xp(double v) { mods.xp += v; return (T) this; }
    public T mining(double v) { mods.mining += v; return (T) this; }
    public T pick(double v) { mods.pickSpeed += v; return (T) this; }
    public T axe(double v) { mods.axeSpeed += v; return (T) this; }
    public T fire(double v) { mods.fireDamage += v; return (T) this; }
    public T projectile(double v) { mods.projectileDamage += v; return (T) this; }
    public T explosion(double v) { mods.explosionDamage += v; return (T) this; }
    public T visibility(double v) { mods.visibility += v; return (T) this; }
    public T vsMobs(double v) { mods.damageVsMobs += v; return (T) this; }
    public T crops(double v) { mods.cropChance += v; return (T) this; }
    public T fish(double v) { mods.fishChance += v; return (T) this; }
    public T food(int v) { mods.extraFood += v; return (T) this; }
    public T repair(double v) { mods.repair += v; return (T) this; }
    public T flag(Stats.Flag f) { mods.flags.add(f); return (T) this; }
}
