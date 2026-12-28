package com.riftfall.item;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.riftfall.Riftfall;
import com.riftfall.core.Affix;
import com.riftfall.core.Rarity;
import com.riftfall.core.Stat;
import com.riftfall.core.Weapon;
import com.riftfall.core.WeaponType;
import com.riftfall.core.Words;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

public class ItemRiftWeapon extends Item {
    public final WeaponType type;

    public ItemRiftWeapon(WeaponType type) {
        this.type = type;
        setUnlocalizedName("riftfall." + type.id());
        setMaxStackSize(1);
        setCreativeTab(Riftfall.TAB);
        setFull3D();
    }

    public static ItemStack stack(Weapon w) {
        ItemStack s = new ItemStack(Riftfall.WEAPONS.get(w.type));
        s.setTagInfo("weapon", write(w));
        return s;
    }

    public static NBTTagCompound write(Weapon w) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("type", w.type.name());
        t.setInteger("rarity", w.rarity.ordinal());
        t.setInteger("level", w.level);
        NBTTagList a = new NBTTagList();
        for (Affix x : w.affixes) a.appendTag(new NBTTagString(x.name()));
        t.setTag("affixes", a);
        return t;
    }

    public static Weapon read(NBTTagCompound t) {
        Weapon w = new Weapon(WeaponType.valueOf(t.getString("type")), Rarity.values()[t.getInteger("rarity")], t.getInteger("level"));
        NBTTagList a = t.getTagList("affixes", 8);
        for (int i = 0; i < a.tagCount(); i++) w.affixes.add(Affix.valueOf(a.getStringTagAt(i)));
        return w;
    }

    public Weapon weapon(ItemStack s) {
        if (s.hasTagCompound() && s.getTagCompound().hasKey("weapon")) {
            try {
                return read(s.getTagCompound().getCompoundTag("weapon"));
            } catch (IllegalArgumentException e) {
                Riftfall.LOG.warn("Ignoring malformed weapon data on " + type);
            }
        }
        return new Weapon(type, Rarity.COMMON, 0);
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        Weapon w = weapon(s);
        return chat(w.rarity) + w.fullName();
    }

    /** The nearest chat colours to verdigris, bronze and rubbed brass. */
    public static EnumChatFormatting chat(Rarity r) {
        switch (r) {
            case RARE: return EnumChatFormatting.DARK_AQUA;
            case EPIC: return EnumChatFormatting.GOLD;
            case LEGENDARY: return EnumChatFormatting.YELLOW;
            case DUO: return EnumChatFormatting.GREEN;
            default: return EnumChatFormatting.WHITE;
        }
    }

    @Override
    public Multimap<String, AttributeModifier> getAttributeModifiers(ItemStack s) {
        Multimap<String, AttributeModifier> m = HashMultimap.create();
        double dmg = type.kind == WeaponType.Kind.MELEE ? weapon(s).damage() - 1 : 1;
        m.put(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName(), new AttributeModifier(itemModifierUUID, "Weapon modifier", dmg, 0));
        return m;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack s, EntityPlayer p, List<String> tip, boolean advanced) {
        Weapon w = weapon(s);
        tip.add(EnumChatFormatting.GRAY + w.rarity.label + " weapon");
        tip.add(EnumChatFormatting.WHITE + Stat.trim(w.damage()) + EnumChatFormatting.GRAY + " damage, " + type.tempo().toLowerCase());
        for (Affix a : w.affixes) tip.add(EnumChatFormatting.YELLOW + a.stat.format(a.amount));
        tip.add(EnumChatFormatting.WHITE + "Attack: " + EnumChatFormatting.GRAY + type.primary + ".");
        if (Words.timed(type)) tip.add(EnumChatFormatting.GRAY + "Click again as each blow ends: +20%.");
        tip.add(EnumChatFormatting.WHITE + "Use: " + EnumChatFormatting.GRAY + type.secondary);
        tip.add(EnumChatFormatting.GRAY + type.trait);
    }

    /** No vanilla shimmer: how good a weapon is shows in how far something has grown through it. See tools/riftart/weapons.py. */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack s) {
        return false;
    }

    /** A new roll of the same weapon should not play the put-away animation, and nor should its data changing. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack from, ItemStack to, boolean slotChanged) {
        return from == null || to == null || from.getItem() != to.getItem();
    }
}
