package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.Gender
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.data.model.UserRole
import com.example.data.repository.DemoSchoolRepository
import com.example.localization.LocalAppStrings
import com.example.localization.stringsFor
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.SunriseSchoolTheme
import com.example.ui.viewmodel.FormValidators
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app name matches Sunrise School`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Sunrise School", appName)
    }

    @Test
    fun `student and teacher validators reject invalid fields and accept valid records`() {
        val invalidStudent = Student(
            admissionNumber = "",
            name = "A",
            fatherName = "Father",
            motherName = "Mother",
            dob = "2016/01/01",
            className = SchoolClass.CLASS_5.label,
            section = "A",
            rollNumber = "1",
            parentMobile = "123",
            address = "Pichhore",
            admissionDate = "2026-04-01"
        )
        assertNotNull(FormValidators.validateStudent(invalidStudent))

        val validStudent = invalidStudent.copy(
            admissionNumber = "SEA-2026-101",
            name = "Aarav Sharma",
            dob = "2016-05-14",
            parentMobile = "9893123456"
        )
        assertNull(FormValidators.validateStudent(validStudent))

        val validTeacher = Teacher(
            employeeId = "EMP-201",
            name = "Anita Verma",
            phone = "9826100202",
            email = "anita@sunrise.edu",
            qualification = "M.Sc. B.Ed.",
            joiningDate = "2020-07-01"
        )
        assertNull(FormValidators.validateTeacher(validTeacher))
    }

    @Test
    fun `demo repository prevents duplicate admission numbers and scopes parent queries`() = runTest {
        val repo = DemoSchoolRepository()
        val duplicateAttempt = repo.saveStudent(
            Student(
                admissionNumber = "SEA-2026-001",
                name = "Duplicate Test",
                fatherName = "Father",
                motherName = "Mother",
                dob = "2016-01-01",
                gender = Gender.MALE.name,
                className = SchoolClass.CLASS_2.label,
                section = "A",
                rollNumber = "9",
                parentMobile = "9893000111",
                address = "Pichhore, Shivpuri",
                admissionDate = "2026-04-01"
            ),
            isNew = true,
            actorName = "Admin"
        )
        assertTrue("Duplicate admission number must fail", duplicateAttempt.isFailure)

        val parentStudents = repo.observeStudents(UserRole.PARENT, "demo_parent_uid").first()
        assertEquals(2, parentStudents.size)
        assertTrue(parentStudents.all { "demo_parent_uid" in it.parentUids })
    }

    @Test
    fun `login screen renders Google Sign-In, Demo Mode, and switches EN to HI`() {
        var currentLang = AppLanguage.EN
        var demoEntered = false

        composeRule.setContent {
            SunriseSchoolTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalAppStrings provides stringsFor(currentLang)
                ) {
                    LoginScreen(
                        currentLanguage = currentLang,
                        onLanguageChange = { currentLang = it },
                        onAuthSuccess = {},
                        onEnterDemoMode = { demoEntered = true }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("enter_demo_mode_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("lang_option_HI").performScrollTo().performClick()
        assertEquals(AppLanguage.HI, currentLang)

        composeRule.onNodeWithTag("enter_demo_mode_button").performScrollTo().performClick()
        assertTrue(demoEntered)
    }
}
