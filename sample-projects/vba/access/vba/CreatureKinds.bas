Attribute VB_Name = "modModel"
Option Compare Database
Option Explicit

Public Const MAX_HIT_POINTS As Long = 999

Public Enum CreatureType
    ctMonstrosity
    ctBeast
    ctAberration
    ctCelestial
    ctDragon
    ctFiend
    ctHumanoid
    ctUndead
End Enum

Public Enum SpeedType
    stWalking
    stFlying
    stSwimming
    stBurrowing
    stClimbing
End Enum
