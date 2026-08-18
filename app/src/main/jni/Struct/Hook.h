
#pragma once

#include <stdio.h>
#include <unistd.h>
#include <stdlib.h>
#include <fcntl.h>
#include <dirent.h>
#include <pthread.h>
#include <imgui.h>
#include <imgui_internal.h>
#include <Il2Cpp.h>
#include <Tools.h>
#include <Vector3.hpp>
#include <Color.h>

#include "obfuscate.h"
#include "Unity/unity.h"
#include "Class.h"
#include "Rect.h"
inline static int g_GlHeight, g_GlWidth;
#include "Bools.h"
#include <math.h>
#include <stdio.h>
typedef char PACKAGENAME;

const char* lineColorNames[] = {
    "Cyan", "Green", "Yellow", "Red", "Pink", "Purple", "Orange", "Blue", "Magenta", "White"
};

const char* colorNames[] = {
    "Cyan", "Green", "Yellow", "Red", "Pink", "Purple", "Orange", "Blue", "Magenta", "White"
};

const char* lineColors[] = {
    "Cyan", "Green", "Yellow", "Red", "Pink", "Purple", "Orange", "Blue", "Magenta", "White"
};

struct cfg {
    bool aimbot;
    int aim_type = 0;
    int aim_target = 1;
	
    struct _esp {
        bool Box;
        bool Line;
        bool Health;
        bool Distance;
        bool IsName;
        bool Path;       
        bool Esp360;
        bool Target;
        bool Info;
		bool EnemiesCount;
		int BoxColorType = 0; // 👈 Default 0 = Cyan
	//	float BoxOpacity = 1.0f;  // 0.0 (fully transparent) to 1.0 (fully visible)
		int LineColorType = 0; // Default Cyan
        float LineThickness = 1.7f;   // Thickness of the ESP line
    }ESP;
}inline Config;

bool kelly = false;
bool isOutsideScreen(ImVec2 pos, ImVec2 screen) {
    if (pos.y < 0) {
        return true;
    }
    if (pos.x > screen.x) {
        return true;
    }
    if (pos.y > screen.y) {
        return true;
    }
    return pos.x < 0;
}

ImVec2 pushToScreenBorder(ImVec2 Pos, ImVec2 screen, int offset) {
    int x = (int) Pos.x;
    int y = (int) Pos.y;
    
    if (Pos.y < 0) {
        y = -offset;
    }
    
    if (Pos.x > screen.x) {
        x = (int) screen.x + offset;
    }
    
    if (Pos.y > screen.y) {
        y = (int) screen.y + offset;
    }
    
    if (Pos.x < 0) {
        x = -offset;
    }
    return ImVec2(x, y);
}

static float tm = 127 / 255.f;

void DrawCircleHealth(ImVec2 position, int health, int max_health, float radius) {
    float a_max = ((3.14159265359f * 2.0f));
    ImU32 healthColor = IM_COL32(45, 180, 45, 255);
    if (health <= (max_health * 0.6)) {
        healthColor = IM_COL32(180, 180, 45, 255);
    }
    if (health < (max_health * 0.3)) {
        healthColor = IM_COL32(180, 45, 45, 255);
    }
    ImGui::GetForegroundDrawList()->PathArcTo(position, radius, (-(a_max / 4.0f)) + (a_max / max_health) * (max_health - health), a_max - (a_max / 4.0f));
    ImGui::GetForegroundDrawList()->PathStroke(healthColor, ImDrawFlags_None, 4);
}



void drawText2(int x, int y, long color, const char *str, float size) {
        ImGui::GetBackgroundDrawList()->AddText(NULL, size, ImVec2(x, y), color, str);
    }


void DrawRectFilled(int x, int y, int w, int h, ImColor color) {
    ImGui::GetBackgroundDrawList()->AddRectFilled(ImVec2(x, y), ImVec2(x + w, y + h),
                                               color, 0, 0);
}


void DrawRectFilledHealth(int x, int y, int w, int h, ImVec4 color) {
    ImGui::GetBackgroundDrawList()->AddRectFilled(ImVec2(x, y), ImVec2(x + w, y + h),
                                               ImGui::ColorConvertFloat4ToU32(color), 0, 0);
}


void DrawTriangle(int x1, int y1, int x2, int y2, int x3, int y3, int color, int T) {
    ImGui::GetBackgroundDrawList()->AddTriangleFilled(ImVec2(x1, y1), ImVec2(x2, y2), ImVec2(x3, y3),
                                                   color);
}



void DrawHealths(Rect box, float entityHealth, float maxHealth, int TeamID, const char* name, long color) {
    float x = box.x - (140 - box.w) / 2;
    float y = box.y;
    char dis[20];
    // sprintf(dis, "%0.fM", d);

    char TeamText[20];
    sprintf(TeamText, "%d", (int)TeamID);
    ImVec4 HPColor = ImVec4{1, 1, 0, 127 / 255.f}; // Màu mặc định cho máu

    if (entityHealth < maxHealth) {
        float healthPercentage = entityHealth / maxHealth;

        if (healthPercentage < 0.3f) {
            HPColor = ImVec4{0.5f, 0.0f, 0.0f, 127 / 255.f}; // Màu đỏ cho máu thấp
        } else if (healthPercentage < 0.6f) {
            HPColor = ImVec4{1, 0, 0, 127 / 255.f}; // Màu cam cho máu trung bình
        }
    }

    tm = 100.f / 255.f;
    DrawRectFilled(x - strlen(name), y - 41, 120 + strlen(name) * 2, 20, color); // Đám mây nền cho tên người chơi
    tm = 255.f / 255.f;
    DrawRectFilled(x - strlen(name), box.y - 41, 25, 20, color);
    if (strlen(TeamText) < 2) {
        drawText2(x + 6 - strlen(name), box.y - 42, ImColor(255,255,255),
                       TeamText, 18.943);//队伍ID
    } else {
        drawText2(x - strlen(name), box.y - 42, ImColor(255,255,255),
                       TeamText, 18.943);//队伍ID
    }
    drawText2(x + 28 - strlen(name), y - 43,
                   ImColor(255,255,255), name, 18.943);//玩家名称
    float maxWidth = 120; // Độ dài tối đa của thanh máu
    float healthBarWidth = entityHealth * maxWidth / maxHealth; // Độ dài thanh máu dựa trên tỷ lệ máu hiện tại và máu tối đa
    DrawRectFilledHealth(x - maxWidth / 2, y - 18, healthBarWidth, 8, HPColor);// cập nhật vị trí và kích thước của thanh máu
    drawText2(x + 125 + strlen(name), y - 43, ImColor(255,255,255), dis,18.943);//距离显示
    DrawTriangle(box.x + box.w / 2 - 10, y - 8, box.x + box.w / 2 + 15 - 10, y - 8,
                 box.x + box.w / 2 - 2, y, ImColor(255,255,255), 1);//第一个左边 第二个右边 第三个底边
}

static float SetFieldOfView = 0, GetFieldOfView = 0;

void DroneView() {
    if (GetFieldOfView == 0) {
        GetFieldOfView = get_fieldOfView();
    }
    if (SetFieldOfView > 0 && GetFieldOfView != 0) {
        set_fieldOfView((float)GetFieldOfView + SetFieldOfView);
    }
    if (SetFieldOfView == 0 && GetFieldOfView != 0) {
        set_fieldOfView((float)GetFieldOfView);
    }
}
bool isVisible(void *enemy)  {
    if(enemy != NULL)  {
         void *hitObj = NULL;
         auto Camera = Transform_GetPosition(Component_GetTransform(Camera_main()));
         auto Target = Transform_GetPosition(Component_GetTransform(Player_GetHeadCollider(enemy)));
         return !Physics_Raycast(Camera, Target, 12, &hitObj);
    }
    return false;
}

void *GetClosestEnemy() {
    float shortestDistance = 9999;
    void* closestEnemy = NULL;   
     
    void* get_MatchGame = Curent_Match();
    void* LocalPlayer = GetLocalPlayer(get_MatchGame);

    if (LocalPlayer != NULL && get_MatchGame != NULL && Enable && get_MatchGame) {
        monoDictionary<uint8_t *, void **> *players = *(monoDictionary<uint8_t*, void **> **)((long)get_MatchGame + ListPlayer);
        
        for (int u = 0; u < players->getNumValues(); u++) {
            void* Player = players->getValues()[u]; 
            if (Player != NULL && !get_isLocalTeam(Player) && !get_IsDieing(Player) && get_isVisible(Player) && get_MaxHP(Player)) {    
                Vector3 PlayerPos = getPosition(Player);
                Vector3 LocalPlayerPos = getPosition(LocalPlayer);
                Vector3 pos2 = WorldToScreenPoint(Camera_main(), PlayerPos);
                bool isFov1 = isFov(Vector3(pos2.x, pos2.y), Vector3(g_GlWidth / 2, g_GlHeight / 2), Fov_Aim);
            
                
                
                
                float distance = Vector3::Distance(LocalPlayerPos, PlayerPos);
                if (distance < 1000) {
                    Vector3 targetDir = Vector3::Normalized(PlayerPos - LocalPlayerPos);
                    float angle = Vector3::Angle(targetDir, GetForward(Component_GetTransform(Camera_main()))) * 100.0;             
            
                    if (angle <= Fov_Aim && isFov1 && angle < shortestDistance) {
                     if(isVisible(Player)) {
                        shortestDistance = angle;
                        closestEnemy = Player;
                    }
                   }
                }
            }
        }
    }
    return closestEnemy;
}

void (*orig_LateUpdate)(void* instance);

void hook_LateUpdate(void* instance) {
    if (orig_LateUpdate)
        orig_LateUpdate(instance);

   if (!Aimbot || !Enable) return;
   
    void* CurrentMatch = Curent_Match();
    void* LocalPlayer = GetLocalPlayer(CurrentMatch);
    void* closestEnemy = GetClosestEnemy();

    if (!CurrentMatch || !LocalPlayer || !closestEnemy)
        return;

    Vector3 EnemyLocation;
    if (AimWhen == 0) {
       
        EnemyLocation = GetHeadPosition(closestEnemy);
    } else if (AimWhen == 1) {
    
        EnemyLocation = GetHipPosition(closestEnemy);
    } else {
        return; 
    }

    Vector3 PlayerLocation = CameraMain(LocalPlayer);
    Quaternion PlayerLook = GetRotationToLocation(EnemyLocation, AimSmoothFactor, PlayerLocation);

    bool IsScopeOn = get_IsSighting(LocalPlayer);
    bool IsFiring = get_IsFiring(LocalPlayer);

    if (Aimauto || (AimFire && IsFiring) || (Socpe && IsScopeOn)) {
        set_aim(LocalPlayer, PlayerLook);
    }
}

inline void DrawESP(float screenWidth, float screenHeight) {
    ImDrawList* draw = ImGui::GetBackgroundDrawList();
    if (!draw) return;



        if (Enable) {
        void* current_Match = Curent_Match();
        void* local_player = GetLocalPlayer(current_Match);

        if (local_player && current_Match) {
            auto* players = *(monoDictionary<uint8_t*, void**>**)((long)current_Match + ListPlayer);
            void* camera = Camera_main();

            if (players && camera) {
                for (int u = 0; u < players->getNumValues(); u++) {
                    void* closestEnemy = players->getValues()[u];
                    if (closestEnemy != local_player && closestEnemy && get_isVisible(closestEnemy) && !get_isLocalTeam(closestEnemy)) {
                        Vector3 Toepos = getPosition(closestEnemy);
                        Vector3 Toeposi = WorldToScreenPoint(camera, Toepos);
                        if (Toeposi.z < 1) continue;

                        Vector3 HeadPos = getPosition(closestEnemy) + Vector3(0, 1.9f, 0);
                        Vector3 HeadPosition = WorldToScreenPoint(camera, HeadPos);
                        if (HeadPosition.z < 1) continue;

                        draw->AddCircle(ImVec2(screenWidth / 2, screenHeight / 2), Fov_Aim, ImColor(255, 255, 255), 0, 1.5f);

                        float distance = Vector3::Distance(getPosition(local_player), Toepos);
                        float Height = abs(HeadPosition.y - Toeposi.y) * (1.2 / 1.1);
                        float Width = Height * 0.50f;
                        Rect rect = Rect(HeadPosition.x - Width / 2.f, screenHeight - HeadPosition.y, Width, Height);

                       if (Config.ESP.Line) {
    ImColor lineColor;

    // 🎯 Select Line Color from Config
    switch (Config.ESP.LineColorType) {
        case 0: lineColor = ImColor(0, 255, 255); break;     // Cyan
        case 1: lineColor = ImColor(0, 255, 0); break;       // Green
        case 2: lineColor = ImColor(255, 255, 0); break;     // Yellow
        case 3: lineColor = ImColor(255, 0, 0); break;       // Red
        case 4: lineColor = ImColor(255, 105, 180); break;   // Pink
        case 5: lineColor = ImColor(128, 0, 128); break;     // Purple
        case 6: lineColor = ImColor(255, 165, 0); break;     // Orange
        case 7: lineColor = ImColor(0, 0, 255); break;       // Blue
        case 8: lineColor = ImColor(255, 0, 255); break;     // Magenta
        case 9: lineColor = ImColor(255, 255, 255); break;   // White
        default: lineColor = ImColor(255, 255, 255); break;
    }

    // 👿 If dying, force red color
    if (get_IsDieing(closestEnemy)) {
        lineColor = ImColor(255, 0, 0);
    }

    // 🧷 Draw the line with dynamic thickness
    draw->AddLine(
        ImVec2(screenWidth / 2, 80),
        ImVec2(rect.x + rect.w / 2, rect.y + rect.h / 35),
        lineColor,
        Config.ESP.LineThickness
    );
}

                         if (Config.ESP.Box) {
    int x = rect.x;
    int y = rect.y;
    int w = rect.w;
    int h = rect.h;

    // 🎯 Select color from Combo
    ImColor baseColor;
    switch (Config.ESP.BoxColorType) {
        case 0: baseColor = ImColor(0, 255, 255); break;     // Cyan
        case 1: baseColor = ImColor(0, 255, 0); break;       // Green
        case 2: baseColor = ImColor(255, 255, 0); break;     // Yellow
        case 3: baseColor = ImColor(255, 0, 0); break;       // Red
        case 4: baseColor = ImColor(255, 105, 180); break;   // Pink
        case 5: baseColor = ImColor(128, 0, 128); break;     // Purple
        case 6: baseColor = ImColor(255, 165, 0); break;     // Orange
        case 7: baseColor = ImColor(0, 0, 255); break;       // Blue
        case 8: baseColor = ImColor(255, 0, 255); break;     // Magenta
        case 9: baseColor = ImColor(255, 255, 255); break;   // White
        default: baseColor = ImColor(0, 255, 255);           // Fallback Cyan
    }

    // 👿 Dying = red, Alive = selected color
    ImU32 boxColor = get_IsDieing(closestEnemy)
        ? ImColor(255, 0, 0, 255)
        : baseColor;

    // ✨Gradient (Top Transparent, Bottom Solid)
    ImVec4 base = baseColor.Value;
    ImColor topColor = ImColor(ImVec4(base.x, base.y, base.z, 0.02f));
    ImColor bottomColor = ImColor(ImVec4(base.x, base.y, base.z, 1.0f));

    // 📦Draw Filled Box with Gradient
    draw->AddRectFilledMultiColor(
        ImVec2(x, y),
        ImVec2(x + w, y + h),
        topColor, topColor,
        bottomColor, bottomColor
    );

    // 📏Outer and Inner Outline
    draw->AddRect(ImVec2(x, y), ImVec2(x + w, y + h), boxColor, visual_esp_box, 0, visual_esp_boxth);
    draw->AddRect(ImVec2(x + 1, y + 1), ImVec2(x + w - 1, y + h - 1), boxColor, visual_esp_box, 0, 1.0f);
}
//==================================== FF IMGUI CODE BY MANIXLIVE ==============================

                        int xx = rect.x + rect.w + 2;
                        int yy = rect.y;

                        if (get_IsDieing(closestEnemy)) {
                            if (Config.ESP.Health) {
                                draw->AddRectFilled(ImVec2(xx, yy), ImVec2(xx + 5, yy + rect.h), ImColor(0, 0, 0, 255));
                                draw->AddRectFilled(ImVec2(xx + 1, yy + rect.h - (rect.h * ((float)GetHp(closestEnemy) / get_MaxHP(closestEnemy)))), ImVec2(xx + 4, yy + rect.h), die);
                            }
                        } else {
                            if (Config.ESP.Health) {
                                long clr = ImColor(0, 255, 0, 255);

                                if (GetHp(closestEnemy) <= (get_MaxHP(closestEnemy) * 0.6)) {
                                    clr = ImColor(255, 255, 0, 255);
                                }

                                if (GetHp(closestEnemy) < (get_MaxHP(closestEnemy) * 0.3)) {
                                    clr = ImColor(255, 0, 0, 255);
                                }

                                draw->AddRectFilled(ImVec2(xx, yy), ImVec2(xx + 5, yy + rect.h), ImColor(0, 0, 0, 255));
                                draw->AddRectFilled(ImVec2(xx + 1, yy + rect.h - (rect.h * ((float)GetHp(closestEnemy) / get_MaxHP(closestEnemy)))), ImVec2(xx + 4, yy + rect.h), clr);
                            }
                        }

                        if (Config.ESP.Info) {
                            monoString* Nick = get_NickName(closestEnemy);
                            std::string names;

                            if (Nick) {
                                int nick_Len = Nick->getLength();
                                for (int i = 0; i < nick_Len; i++) {
                                    char data = get_Chars(Nick, i);
                                    names += isascii(data) ? data : '?';
                                }
                            }

                            std::string nickname3 = "[" + int_to_string((int)distance) + "] " + names;
                            ImVec2 nicksize = ImGui::CalcTextSize(nickname3.c_str());

                            if (get_IsDieing(closestEnemy)) {
                                draw->AddText(ImVec2(rect.x + (rect.w / 2) - (nicksize.x / 2), rect.y - nicksize.y), ImColor(255, 0, 0), nickname3.c_str());
                            } else {
                                draw->AddText(ImVec2(rect.x + (rect.w / 2) - (nicksize.x / 2), rect.y - nicksize.y), ImColor(255, 255, 0), nickname3.c_str());
                            }
                        }
                    }
                }
            }
        }
    }
}





